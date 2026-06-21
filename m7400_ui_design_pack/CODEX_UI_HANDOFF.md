# M7400 USB 打印：Codex UI 交接说明

## 目标
家里有台联想M7400Pro打印机，由于不能wifi联网，通过电脑usb连接可实现打印，于是试了试通过手机otg方式连接实现打印。
网上大多是趣打印的方案，这个app需要收费，借鉴这个软件实现了当前app打印功能
使用 Jetpack Compose + Material 3 实现一个离线 USB 打印 App。Brother DCP-7080 是 App 内置的兼容协议配置，不调用 Brother 官方 App，也不要求用户另装驱动。

## 主流程与界面状态

1. `HOME_EMPTY`：点击“选择文件”，调用 Android `ACTION_OPEN_DOCUMENT`。
2. `FILE_SELECTED`：展示文件、驱动、A4、方向、页码和份数；点击“开始打印”。
3. `DRIVER_SELECT`：BottomSheet，默认选中 `Brother DCP-7080 兼容驱动`；确认后保存到 DataStore。
4. `USB_CONNECT`：未发现 USB Printer Class 设备时展示接线引导；持续监听 `ACTION_USB_DEVICE_ATTACHED`。
5. `USB_PERMISSION`：调用 `UsbManager.requestPermission()`；该授权框由 Android 系统绘制，App 不实现自定义 Dialog。
6. `PRINTING`：显示当前页、总页数和阶段进度；取消时停止编码及 USB 发送。
7. `SUCCESS`：准确文案是“打印任务已发送”，不要写成“打印完成”。
8. `USB_ERROR`：拔线、超时或 bulkTransfer 失败时展示错误码和恢复入口。
9. `WORD_ROUTE`：DOC/DOCX 交给 WPS/Word 排版，再通过 Android PrintService 回到本 App；PDF、JPG、PNG、WebP 可直接打印。

## 建议的 Compose 组件

- `PrinterStatusCard(status)`
- `FilePickerCard(onPickFile)`
- `SelectedFileCard(file, onReplace)`
- `PrintSettingsCard(settings, onDriverClick, onPaperClick, onOrientationClick, onRangeClick, onCopiesChange)`
- `PrimaryPrintButton(enabled, onClick)`
- `DriverSelectionSheet(profile, remember, onConfirm)`
- `UsbConnectionSheet(onCancel)`
- `PrintingScreen(progress, currentPage, totalPages, onCancel)`
- `PrintResultScreen(result, onRetry, onDone)`

## 状态模型

```kotlin
sealed interface PrintUiState {
    data object HomeEmpty : PrintUiState
    data class FileSelected(val file: SelectedFile, val settings: PrintSettings) : PrintUiState
    data class WaitingForUsb(val job: PendingPrintJob) : PrintUiState
    data class Printing(val progress: PrintProgress) : PrintUiState
    data class Success(val summary: PrintSummary) : PrintUiState
    data class Error(val code: PrintErrorCode, val message: String) : PrintUiState
}
```

不要用界面状态直接控制底层 USB 生命周期；由 Repository/Service 管理连接和任务，ViewModel 只订阅状态。

## 固定的第一版能力

- 打印机：Lenovo M7400 Pro
- 兼容配置：Brother DCP-7080 / PJL-HBP
- 纸张：A4
- 分辨率：600 DPI
- 输出：黑白、单面
- 直接文件：PDF、JPG、PNG、WebP
- Word：通过外部排版 App + Android PrintService

## 图片对应关系

- `00_ui_flow_overview.png`：九个状态的总览
- `01_home_empty.png`：首页空状态
- `02_file_selected.png`：文件和打印设置
- `03_driver_select.png`：驱动 BottomSheet
- `04_usb_connect.png`：OTG 连接引导
- `05_usb_permission_system.png`：系统 USB 授权示意
- `06_printing.png`：打印进度
- `07_success.png`：发送成功
- `08_usb_error.png`：USB 中断
- `09_word_route.png`：Word 文档分流

## 实现边界

- 不伪造 Android USB 权限弹窗。
- 不依赖 Brother 官方 SDK 或外部驱动 App。
- 不把 PDF/Word 原始字节直接写入 USB；打印数据由 PJL/HBP 编码器产生。
- 一次只执行一个 USB 打印任务。
