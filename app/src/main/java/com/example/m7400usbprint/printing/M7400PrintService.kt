package com.example.m7400usbprint.printing

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.print.PrintAttributes
import android.print.PrinterCapabilitiesInfo
import android.print.PrinterId
import android.print.PrinterInfo
import android.printservice.PrintJob
import android.printservice.PrintService
import android.printservice.PrinterDiscoverySession
import com.example.m7400usbprint.model.FileKind
import com.example.m7400usbprint.model.PendingPrintJob
import com.example.m7400usbprint.model.PrintSettings
import com.example.m7400usbprint.model.SelectedFile
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class M7400PrintService : PrintService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val jobs = mutableMapOf<String, Job>()
    private val printLock = Mutex()

    override fun onCreatePrinterDiscoverySession(): PrinterDiscoverySession = UsbDiscoverySession()

    override fun onPrintJobQueued(printJob: PrintJob) {
        val id = printJob.id.toString()
        if (jobs.containsKey(id)) return
        val work = scope.launch {
            var temp: File? = null
            try {
                printLock.withLock {
                    if (!printJob.start()) return@withLock
                    val info = printJob.info
                    val deviceName = info.printerId?.localId
                        ?: throw IllegalStateException("未选择 USB 打印机。")
                    val copies = info.copies.coerceAtLeast(1)
                    if (copies > 99) throw IllegalStateException("最多支持 99 份。")
                    val ranges = info.pages?.map { it.start..it.end }
                    val input = printJob.document.data
                        ?: throw IllegalStateException("无法读取系统打印文档。")
                    try {
                        withContext(Dispatchers.IO) {
                            val file = File.createTempFile("system-print-", ".pdf", cacheDir)
                            temp = file
                            ParcelFileDescriptor.AutoCloseInputStream(input).use { source ->
                                FileOutputStream(file).use { output ->
                                    val buffer = ByteArray(32 * 1024)
                                    while (true) {
                                        coroutineContext.ensureActive()
                                        val count = source.read(buffer)
                                        if (count < 0) break
                                        output.write(buffer, 0, count)
                                    }
                                }
                            }
                        }
                    } finally {
                        runCatching { input.close() }
                    }
                    val file = checkNotNull(temp)
                    val job = PendingPrintJob(
                        file = SelectedFile(Uri.fromFile(file).toString(), info.label, "application/pdf", "", null, FileKind.Pdf),
                        settings = PrintSettings(copies = copies),
                    )
                    UsbPrintRepository(applicationContext).submitPages(job, deviceName, ranges).collect { progress ->
                        printJob.setProgress(progress.fraction)
                        printJob.setStatus(progress.stage)
                    }
                    printJob.complete()
                }
            } catch (error: CancellationException) {
                printJob.cancel()
                throw error
            } catch (error: Exception) {
                printJob.fail(error.message ?: "打印失败，请检查 USB 连接和授权。")
            } finally {
                temp?.delete()
                jobs.remove(id)
            }
        }
        jobs[id] = work
        work.invokeOnCompletion { jobs.remove(id, work) }
    }

    override fun onRequestCancelPrintJob(printJob: PrintJob) {
        jobs[printJob.id.toString()]?.cancel()
        printJob.cancel()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private inner class UsbDiscoverySession : PrinterDiscoverySession() {
        private val usbManager = getSystemService(UsbManager::class.java)
        private val known = mutableSetOf<PrinterId>()
        private var registered = false
        private val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = refresh()
        }

        override fun onStartPrinterDiscovery(priorityList: MutableList<PrinterId>) {
            if (!registered) {
                val filter = IntentFilter().apply {
                    addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                    addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
                }
                if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
                else registerReceiver(receiver, filter)
                registered = true
            }
            refresh()
        }

        private fun refresh() {
            val printers = usbManager.deviceList.values.filter { it.isPrinter() }.map { device ->
                val id = generatePrinterId(device.deviceName)
                val capabilities = PrinterCapabilitiesInfo.Builder(id)
                    .addMediaSize(PrintAttributes.MediaSize.ISO_A4, true)
                    .addResolution(PrintAttributes.Resolution("300dpi", "300 DPI", 300, 300), true)
                    .setMinMargins(PrintAttributes.Margins(0, 0, 0, 0))
                    .setColorModes(PrintAttributes.COLOR_MODE_MONOCHROME, PrintAttributes.COLOR_MODE_MONOCHROME)
                    .setDuplexModes(PrintAttributes.DUPLEX_MODE_NONE, PrintAttributes.DUPLEX_MODE_NONE)
                    .build()
                PrinterInfo.Builder(id, device.productName ?: "USB 打印机", PrinterInfo.STATUS_IDLE)
                    .setDescription(if (usbManager.hasPermission(device)) "USB OTG" else "请先在 M7400 USB 打印中授权")
                    .setCapabilities(capabilities)
                    .build()
            }
            val current = printers.map { it.id }.toSet()
            val removed = known - current
            if (removed.isNotEmpty()) removePrinters(removed.toList())
            if (printers.isNotEmpty()) addPrinters(printers)
            known.clear()
            known.addAll(current)
        }

        private fun UsbDevice.isPrinter(): Boolean = deviceClass == UsbConstants.USB_CLASS_PRINTER ||
            (0 until interfaceCount).any { getInterface(it).interfaceClass == UsbConstants.USB_CLASS_PRINTER }

        override fun onStopPrinterDiscovery() {
            if (registered) {
                unregisterReceiver(receiver)
                registered = false
            }
        }

        override fun onValidatePrinters(printerIds: MutableList<PrinterId>) = refresh()
        override fun onStartPrinterStateTracking(printerId: PrinterId) = refresh()
        override fun onStopPrinterStateTracking(printerId: PrinterId) = Unit
        override fun onDestroy() = onStopPrinterDiscovery()
    }
}
