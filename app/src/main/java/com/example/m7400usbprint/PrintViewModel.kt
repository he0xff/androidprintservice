package com.example.m7400usbprint

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.m7400usbprint.data.DriverPreferenceStore
import com.example.m7400usbprint.model.BuiltInDrivers
import com.example.m7400usbprint.model.M7400UiState
import com.example.m7400usbprint.model.PendingPrintJob
import com.example.m7400usbprint.model.PrintErrorCode
import com.example.m7400usbprint.model.PrintSettings
import com.example.m7400usbprint.model.PrintSummary
import com.example.m7400usbprint.model.PrintUiState
import com.example.m7400usbprint.model.SelectedFile
import com.example.m7400usbprint.printing.FakePrintRepository
import com.example.m7400usbprint.printing.PrintJobException
import com.example.m7400usbprint.printing.PrintRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PrintViewModel(
    private val driverPreferenceStore: DriverPreferenceStore,
    private val printRepository: PrintRepository = FakePrintRepository(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(M7400UiState())
    val uiState: StateFlow<M7400UiState> = _uiState.asStateFlow()

    private var activePrintJob: Job? = null
    private var lastPendingJob: PendingPrintJob? = null
    private var lastUsbDeviceName: String? = null

    init {
        viewModelScope.launch {
            driverPreferenceStore.selectedDriver.collect { driver ->
                _uiState.update { state ->
                    val settings = state.settings.copy(driver = driver)
                    state.copy(
                        settings = settings,
                        screen = state.screen.withSettings(settings),
                    )
                }
            }
        }
    }

    fun onFilePicked(file: SelectedFile) {
        _uiState.update { state ->
            if (file.canPrintDirectly) {
                state.copy(
                    screen = PrintUiState.FileSelected(file = file, settings = state.settings),
                    showDriverSheet = false,
                    showUsbSheet = false,
                    usbNotice = null,
                )
            } else {
                state.copy(
                    screen = PrintUiState.WordRoute(file = file),
                    showDriverSheet = false,
                    showUsbSheet = false,
                    usbNotice = null,
                )
            }
        }
    }

    fun onShowDriverSheet() {
        _uiState.update { it.copy(showDriverSheet = true) }
    }

    fun onDismissDriverSheet() {
        _uiState.update { it.copy(showDriverSheet = false) }
    }

    fun onConfirmDriver(driverId: String, remember: Boolean) {
        val driver = BuiltInDrivers.all.firstOrNull { it.id == driverId } ?: BuiltInDrivers.brotherDcp7030
        _uiState.update { state ->
            val settings = state.settings.copy(driver = driver)
            state.copy(
                settings = settings,
                screen = state.screen.withSettings(settings),
                showDriverSheet = false,
            )
        }
        if (remember) {
            viewModelScope.launch {
                driverPreferenceStore.saveDriver(driver)
            }
        }
    }

    fun onCopiesChange(delta: Int) {
        _uiState.update { state ->
            val settings = state.settings.copy(
                copies = (state.settings.copies + delta).coerceIn(1, 99),
            )
            state.copy(
                settings = settings,
                screen = state.screen.withSettings(settings),
            )
        }
    }

    fun onStartPrint() {
        val selected = _uiState.value.screen as? PrintUiState.FileSelected ?: return
        val job = PendingPrintJob(file = selected.file, settings = selected.settings)
        lastPendingJob = job
        _uiState.update {
            it.copy(
                screen = PrintUiState.WaitingForUsb(job),
                showUsbSheet = true,
                usbNotice = null,
            )
        }
    }

    fun onCancelUsbConnection() {
        val job = (_uiState.value.screen as? PrintUiState.WaitingForUsb)?.job ?: lastPendingJob
        _uiState.update { state ->
            if (job != null) {
                state.copy(
                    screen = PrintUiState.FileSelected(job.file, state.settings),
                    showUsbSheet = false,
                    usbNotice = null,
                )
            } else {
                state.copy(showUsbSheet = false, usbNotice = null)
            }
        }
    }

    fun onUsbPermissionUnavailable() {
        _uiState.update {
            it.copy(
                showUsbSheet = true,
                usbNotice = "未发现 USB Printer Class 设备，请确认打印机已开机并通过 OTG 数据线连接。",
            )
        }
    }

    fun onUsbPermissionDenied() {
        _uiState.update {
            it.copy(
                screen = PrintUiState.Error(
                    code = PrintErrorCode.USB_PERMISSION_DENIED,
                    message = "系统 USB 授权未通过，请重新连接打印机并在授权框中点击允许。",
                ),
                showUsbSheet = false,
                usbNotice = null,
            )
        }
    }

    fun onUsbPermissionGranted(usbDeviceName: String?) {
        val job = (_uiState.value.screen as? PrintUiState.WaitingForUsb)?.job ?: lastPendingJob ?: return
        lastUsbDeviceName = usbDeviceName
        startPrint(job, usbDeviceName)
    }

    fun onCancelPrinting() {
        activePrintJob?.cancel()
        val job = lastPendingJob
        _uiState.update { state ->
            if (job != null) {
                state.copy(
                    screen = PrintUiState.FileSelected(job.file, state.settings),
                    showUsbSheet = false,
                    usbNotice = null,
                )
            } else {
                state.copy(
                    screen = PrintUiState.HomeEmpty,
                    showUsbSheet = false,
                    usbNotice = null,
                )
            }
        }
    }

    fun onRetryConnection() {
        val job = lastPendingJob ?: return
        _uiState.update {
            it.copy(
                screen = PrintUiState.WaitingForUsb(job),
                showUsbSheet = true,
                usbNotice = null,
            )
        }
    }

    fun onDone() {
        activePrintJob?.cancel()
        activePrintJob = null
        lastPendingJob = null
        lastUsbDeviceName = null
        _uiState.update {
            it.copy(
                screen = PrintUiState.HomeEmpty,
                showDriverSheet = false,
                showUsbSheet = false,
                usbNotice = null,
            )
        }
    }

    fun onPrintAgain() {
        val job = lastPendingJob ?: return
        _uiState.update {
            it.copy(
                screen = PrintUiState.FileSelected(job.file, it.settings),
                showDriverSheet = false,
                showUsbSheet = false,
                usbNotice = null,
            )
        }
    }

    fun onUsbDisconnectedDuringPrint() {
        activePrintJob?.cancel()
        _uiState.update {
            it.copy(
                screen = PrintUiState.Error(
                    code = PrintErrorCode.USB_DISCONNECTED,
                    message = "打印过程中检测到连接中断。请重新连接 USB OTG 数据线后重试。",
                ),
                showUsbSheet = false,
                usbNotice = null,
            )
        }
    }

    private fun startPrint(job: PendingPrintJob, usbDeviceName: String?) {
        activePrintJob?.cancel()
        lastPendingJob = job
        lastUsbDeviceName = usbDeviceName
        _uiState.update {
            it.copy(
                screen = PrintUiState.Printing(
                    progress = com.example.m7400usbprint.model.PrintProgress(
                        currentPage = 0,
                        totalPages = job.totalPages,
                        percent = 0,
                        stage = "正在准备打印数据",
                    ),
                ),
                showUsbSheet = false,
                usbNotice = null,
            )
        }
        activePrintJob = viewModelScope.launch {
            try {
                var sentPages = 0
                printRepository.submit(job, usbDeviceName).collect { progress ->
                    sentPages = progress.currentPage
                    _uiState.update {
                        it.copy(screen = PrintUiState.Printing(progress))
                    }
                }
                _uiState.update {
                    it.copy(
                        screen = PrintUiState.Success(
                            PrintSummary(
                                fileName = job.file.name,
                                pages = sentPages,
                                driverName = "Brother DCP-7030 兼容 USB 光栅测试",
                            ),
                        ),
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: PrintJobException) {
                _uiState.update {
                    it.copy(
                        screen = PrintUiState.Error(
                            code = error.code,
                            message = error.message ?: "打印失败。",
                        ),
                        showUsbSheet = false,
                        usbNotice = null,
                    )
                }
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        screen = PrintUiState.Error(
                            code = PrintErrorCode.PRINT_FAILED,
                            message = error.message ?: "打印数据生成或 USB 发送失败。",
                        ),
                        showUsbSheet = false,
                        usbNotice = null,
                    )
                }
            }
        }
    }

    private fun PrintUiState.withSettings(settings: PrintSettings): PrintUiState =
        when (this) {
            is PrintUiState.FileSelected -> copy(settings = settings)
            is PrintUiState.WaitingForUsb -> copy(job = job.copy(settings = settings))
            else -> this
        }

    companion object {
        fun factory(
            driverPreferenceStore: DriverPreferenceStore,
            printRepository: PrintRepository = FakePrintRepository(),
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(PrintViewModel::class.java)) {
                        return PrintViewModel(driverPreferenceStore, printRepository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }
    }
}
