package com.example.m7400usbprint

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import com.example.m7400usbprint.data.DriverPreferenceStore
import com.example.m7400usbprint.data.FileMetadataReader
import com.example.m7400usbprint.model.SelectedFile
import com.example.m7400usbprint.printing.UsbPrintRepository
import com.example.m7400usbprint.ui.M7400PrintApp

class MainActivity : ComponentActivity() {
    private val viewModel: PrintViewModel by viewModels {
        PrintViewModel.factory(
            driverPreferenceStore = DriverPreferenceStore(applicationContext),
            printRepository = UsbPrintRepository(applicationContext),
        )
    }
    private var pendingUsbDeviceName: String? = null

    private val openDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            persistReadPermission(uri)
            viewModel.onFilePicked(FileMetadataReader.read(this, uri))
        }
    }

    private val usbPermissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == ACTION_USB_SETUP_PERMISSION) {
                val message = if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                    "USB 打印机授权成功，可在 WPS 中打印"
                } else {
                    "USB 打印机未授权，请重试并选择允许"
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                return
            }
            if (intent.action != ACTION_USB_PERMISSION) return
            val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
            val device = intent.usbDeviceExtra()
            if (granted) {
                viewModel.onUsbPermissionGranted(device?.deviceName ?: pendingUsbDeviceName)
            } else {
                viewModel.onUsbPermissionDenied()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        registerUsbPermissionReceiver()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            M7400PrintApp(
                uiState = uiState,
                onPickFile = { openDocumentLauncher.launch(SUPPORTED_MIME_TYPES) },
                onOpenExternal = ::openFileInDocumentApp,
                onAuthorizePrinter = ::requestUsbSetupPermission,
                onOpenPrintSettings = {
                    runCatching { startActivity(Intent(Settings.ACTION_PRINT_SETTINGS)) }
                        .onFailure { Toast.makeText(this, "无法打开系统打印设置，请在手机设置中搜索打印", Toast.LENGTH_LONG).show() }
                },
                onShowDriverSheet = viewModel::onShowDriverSheet,
                onDismissDriverSheet = viewModel::onDismissDriverSheet,
                onConfirmDriver = viewModel::onConfirmDriver,
                onCopiesChange = viewModel::onCopiesChange,
                onStartPrint = viewModel::onStartPrint,
                onDismissUsbSheet = viewModel::onCancelUsbConnection,
                onCheckUsbConnection = ::requestUsbPermissionForPrinter,
                onCancelPrinting = viewModel::onCancelPrinting,
                onRetryConnection = viewModel::onRetryConnection,
                onDone = viewModel::onDone,
                onPrintAgain = viewModel::onPrintAgain,
            )
        }
    }

    override fun onDestroy() {
        unregisterReceiver(usbPermissionReceiver)
        super.onDestroy()
    }

    private fun persistReadPermission(uri: Uri) {
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    private fun openFileInDocumentApp(file: SelectedFile) {
        val uri = Uri.parse(file.uri)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, file.mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching {
            startActivity(Intent.createChooser(intent, "使用文档应用打开"))
        }.onFailure { error ->
            if (error is ActivityNotFoundException) {
                Toast.makeText(this, "未找到可打开 Word 文档的应用", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "无法打开文档应用", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun requestUsbPermissionForPrinter() {
        val usbManager = getSystemService(UsbManager::class.java)
        val printer = usbManager.deviceList.values.firstOrNull { it.isPrinterClassDevice() }
        if (printer == null) {
            viewModel.onUsbPermissionUnavailable()
            return
        }

        pendingUsbDeviceName = printer.deviceName
        if (usbManager.hasPermission(printer)) {
            viewModel.onUsbPermissionGranted(printer.deviceName)
            return
        }

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        val permissionIntent = PendingIntent.getBroadcast(
            this,
            0,
            Intent(ACTION_USB_PERMISSION).setPackage(packageName),
            flags,
        )
        usbManager.requestPermission(printer, permissionIntent)
    }

    private fun requestUsbSetupPermission() {
        val usbManager = getSystemService(UsbManager::class.java)
        val printer = usbManager.deviceList.values.firstOrNull { it.isPrinterClassDevice() }
        if (printer == null) {
            Toast.makeText(this, "未找到 USB 打印机，请检查 OTG 连接", Toast.LENGTH_LONG).show()
            return
        }
        if (usbManager.hasPermission(printer)) {
            Toast.makeText(this, "USB 打印机已授权，可在 WPS 中打印", Toast.LENGTH_LONG).show()
            return
        }
        val permissionIntent = PendingIntent.getBroadcast(
            this, 1, Intent(ACTION_USB_SETUP_PERMISSION).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        usbManager.requestPermission(printer, permissionIntent)
    }

    @Suppress("DEPRECATION")
    private fun Intent.usbDeviceExtra(): UsbDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            getParcelableExtra(UsbManager.EXTRA_DEVICE)
        }
    }

    private fun UsbDevice.isPrinterClassDevice(): Boolean {
        if (deviceClass == UsbConstants.USB_CLASS_PRINTER) return true
        for (index in 0 until interfaceCount) {
            if (getInterface(index).interfaceClass == UsbConstants.USB_CLASS_PRINTER) return true
        }
        return false
    }

    private fun registerUsbPermissionReceiver() {
        val filter = IntentFilter(ACTION_USB_PERMISSION).apply { addAction(ACTION_USB_SETUP_PERMISSION) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(usbPermissionReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(usbPermissionReceiver, filter)
        }
    }

    companion object {
        private const val ACTION_USB_PERMISSION = "com.example.m7400usbprint.USB_PERMISSION"
        private const val ACTION_USB_SETUP_PERMISSION = "com.example.m7400usbprint.USB_SETUP_PERMISSION"
        private val SUPPORTED_MIME_TYPES = arrayOf(
            "application/pdf",
            "image/jpeg",
            "image/png",
            "image/webp",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        )
    }
}
