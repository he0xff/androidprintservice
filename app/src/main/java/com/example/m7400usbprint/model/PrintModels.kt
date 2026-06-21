package com.example.m7400usbprint.model

enum class FileKind(val badge: String, val label: String) {
    Pdf("PDF", "PDF"),
    Image("IMG", "图片"),
    Word("DOCX", "Word 文档"),
    Unknown("FILE", "文件"),
}

data class SelectedFile(
    val uri: String,
    val name: String,
    val mimeType: String,
    val sizeLabel: String,
    val pageCount: Int?,
    val kind: FileKind,
) {
    val canPrintDirectly: Boolean
        get() = kind == FileKind.Pdf || kind == FileKind.Image
}

data class PrintSettings(
    val driver: DriverProfile = BuiltInDrivers.brotherDcp7030,
    val paper: String = "A4",
    val orientation: String = "自动",
    val pageRange: String = "全部页面",
    val copies: Int = 1,
)

data class PendingPrintJob(
    val file: SelectedFile,
    val settings: PrintSettings,
) {
    val totalPages: Int = file.pageCount ?: 8
}

data class PrintProgress(
    val currentPage: Int,
    val totalPages: Int,
    val percent: Int,
    val stage: String,
) {
    val fraction: Float = percent.coerceIn(0, 100) / 100f
}

data class PrintSummary(
    val fileName: String,
    val pages: Int,
    val driverName: String,
)

enum class PrintErrorCode {
    USB_DISCONNECTED,
    USB_PERMISSION_DENIED,
    NO_USB_PRINTER,
    PRINT_FAILED,
    CANCELLED,
}

sealed interface PrintUiState {
    data object HomeEmpty : PrintUiState
    data class FileSelected(val file: SelectedFile, val settings: PrintSettings) : PrintUiState
    data class WordRoute(val file: SelectedFile) : PrintUiState
    data class WaitingForUsb(val job: PendingPrintJob) : PrintUiState
    data class Printing(val progress: PrintProgress) : PrintUiState
    data class Success(val summary: PrintSummary) : PrintUiState
    data class Error(val code: PrintErrorCode, val message: String) : PrintUiState
}

data class M7400UiState(
    val screen: PrintUiState = PrintUiState.HomeEmpty,
    val settings: PrintSettings = PrintSettings(),
    val showDriverSheet: Boolean = false,
    val showUsbSheet: Boolean = false,
    val usbNotice: String? = null,
)
