# M7400 USB 打印

Kotlin + Jetpack Compose + Material 3 的 Android UI 骨架，按当前目录中的 UI 设计包实现完整打印流程。

## 当前版本

- 单 Activity：`MainActivity`
- UI 状态机：`PrintViewModel` + `StateFlow`
- 页面：首页空状态、文件已选、驱动选择、USB 连接、打印进度、发送成功、USB 异常、Word 分流
- 文件选择：Android `ACTION_OPEN_DOCUMENT`
- USB 授权：调用 `UsbManager.requestPermission()`，授权框由 Android 系统绘制
- 打印：`UsbPrintRepository` 会渲染 PDF 首页/图片，并通过 USB bulkTransfer 发送 Brother DCP-7030 兼容测试数据流
- 驱动：内置 `Brother DCP-7030 兼容驱动`，用于 Lenovo M7400 Pro 测试

## 工程结构

```text
app/src/main/java/com/example/m7400usbprint/
  MainActivity.kt                  # 系统文件选择、USB 权限、外部 Word 应用分流
  PrintViewModel.kt                # 单向数据流和 UI 状态机
  data/
    DriverPreferenceStore.kt       # DataStore 保存默认驱动
    FileMetadataReader.kt          # 读取文件名、大小、PDF 页数
  model/
    DriverProfile.kt
    PrintModels.kt
  printing/
    PrintRepository.kt             # 假打印仓库，后续替换真实打印服务
  ui/
    M7400PrintApp.kt
    components/
    screens/
    theme/
```

## 构建

本机需要 Android SDK，当前 `local.properties` 指向：

```properties
sdk.dir=E\:\\Android\\Android_SDK
```

如 SDK 不在这个位置，请改成本机路径。然后运行：

```powershell
.\gradlew.bat :app:assembleDebug
```

如果没有 Gradle Wrapper，也可以用本机 Gradle 或 Android Studio 直接打开项目。

## 后续接真实打印

1. 继续根据 Lenovo M7400 Pro 的实测反馈调整 Brother DCP-7030 兼容数据流。
2. 如测试版能出纸，再扩展多页 PDF、份数、页码范围和更高分辨率。
3. 如测试版无动作，需要抓取趣打印选择 DCP-7030 后的 USB 数据，确认是否还有私有指令差异。
4. DOC/DOCX 继续走 WPS/Word + Android PrintService，不把 Word 原始字节直接写入 USB。
