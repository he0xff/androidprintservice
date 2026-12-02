package com.example.m7400usbprint.printing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.net.Uri
import com.example.m7400usbprint.model.FileKind
import com.example.m7400usbprint.model.PendingPrintJob
import com.example.m7400usbprint.model.PrintErrorCode
import com.example.m7400usbprint.model.PrintProgress
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val usbPrintMutex = Mutex()

class UsbPrintRepository(
    context: Context,
) : PrintRepository {
    private val appContext = context.applicationContext

    override fun submit(job: PendingPrintJob, usbDeviceName: String?): Flow<PrintProgress> =
        submitPages(job, usbDeviceName, null)

    fun submitPages(job: PendingPrintJob, usbDeviceName: String?, ranges: List<IntRange>?): Flow<PrintProgress> = flow {
        emit(
            PrintProgress(
                currentPage = 0,
                totalPages = 1,
                percent = 5,
                stage = "正在查找 USB 打印机",
            ),
        )

        val usbManager = appContext.getSystemService(UsbManager::class.java)
            ?: throw PrintJobException(PrintErrorCode.NO_USB_PRINTER, "系统 USB 服务不可用。")
        val devices = usbManager.deviceList.values.toList()
        val device = if (usbDeviceName != null) {
            devices.firstOrNull { it.deviceName == usbDeviceName }
                ?: throw PrintJobException(
                    PrintErrorCode.NO_USB_PRINTER,
                    "授权的 USB 设备已断开：$usbDeviceName。当前设备：${devices.describe(usbManager)}",
                )
        } else {
            devices.firstOrNull { it.findPrinterInterface() != null }
        } ?: throw PrintJobException(
            PrintErrorCode.NO_USB_PRINTER,
            "未发现 USB Printer Class 设备。当前设备：${devices.describe(usbManager)}",
        )

        if (!usbManager.hasPermission(device)) {
            throw PrintJobException(
                PrintErrorCode.USB_PERMISSION_DENIED,
                "应用没有目标 USB 打印机权限。目标：${device.describe(usbManager)}。请拔插打印机后点重新连接，并在系统授权框中选择允许。",
            )
        }

        val printerInterface = device.findPrinterInterface()
            ?: throw PrintJobException(PrintErrorCode.NO_USB_PRINTER, "已连接设备没有可用的打印机接口。")
        val outEndpoint = printerInterface.findBulkOutEndpoint()
            ?: throw PrintJobException(PrintErrorCode.NO_USB_PRINTER, "已连接设备没有 USB bulk OUT 端点。")

        val builder = BrotherLaserRasterJobBuilder(appContext)
        val pageCount = builder.pageCount(job)
        val pages = (0 until pageCount).filter { index -> ranges == null || ranges.any { index in it } }
        if (pages.isEmpty()) {
            throw PrintJobException(PrintErrorCode.PRINT_FAILED, "没有可打印的选定页面。")
        }
        val copies = job.settings.copies.coerceIn(1, 99)
        val totalPages = pages.size * copies
        emit(
            PrintProgress(
                currentPage = 0,
                totalPages = totalPages,
                percent = 5,
                stage = "正在打开 USB 通道",
            ),
        )

        usbPrintMutex.withLock {
        val connection = usbManager.openDevice(device)
            ?: throw PrintJobException(PrintErrorCode.USB_DISCONNECTED, "无法打开 USB 打印机，请重新插拔 OTG 线。")
        try {
            if (!connection.claimInterface(printerInterface, true)) {
                throw PrintJobException(PrintErrorCode.USB_DISCONNECTED, "无法占用打印机 USB 接口。")
            }
            try {
                var completedPages = 0
                for (copy in 0 until copies) {
                    for (pageIndex in pages) {
                        coroutineContext.ensureActive()
                        val label = "第 ${copy + 1} 份，第 ${pageIndex + 1} / $pageCount 页"
                        emit(PrintProgress(completedPages, totalPages, 5 + (completedPages.toLong() * 90 / totalPages).toInt(), "正在渲染$label"))
                        val payload = builder.build(job, pageIndex)
                        writePayload(connection, outEndpoint, payload) { sent, total ->
                            val pageFraction = sent.toDouble() / total
                            val percent = (5 + (completedPages + pageFraction) * 90 / totalPages).toInt().coerceIn(5, 95)
                            emit(
                                PrintProgress(
                                    currentPage = completedPages,
                                    totalPages = totalPages,
                                    percent = percent,
                                    stage = "正在发送$label：${sent / 1024} KB / ${total / 1024} KB",
                                ),
                            )
                        }
                        completedPages++
                    }
                }
            } finally {
                connection.releaseInterface(printerInterface)
            }
        } finally {
            connection.close()
        }
        }

        emit(
            PrintProgress(
                currentPage = totalPages,
                totalPages = totalPages,
                percent = 100,
                stage = "数据已写入 USB 打印机",
            ),
        )
    }.flowOn(Dispatchers.IO)

    private suspend fun writePayload(
        connection: UsbDeviceConnection,
        endpoint: UsbEndpoint,
        payload: ByteArray,
        onProgress: suspend (sent: Int, total: Int) -> Unit,
    ) {
        var offset = 0
        while (offset < payload.size) {
            coroutineContext.ensureActive()
            val chunkSize = minOf(USB_WRITE_CHUNK_BYTES, payload.size - offset)
            val written = connection.bulkTransfer(
                endpoint,
                payload,
                offset,
                chunkSize,
                USB_WRITE_TIMEOUT_MS,
            )
            if (written <= 0) {
                throw PrintJobException(
                    PrintErrorCode.USB_DISCONNECTED,
                    "USB 写入失败，已发送 ${offset / 1024} KB 后中断。",
                )
            }
            offset += written
            onProgress(offset, payload.size)
        }
    }

    private fun UsbDevice.findPrinterInterface(): UsbInterface? {
        for (index in 0 until interfaceCount) {
            val usbInterface = getInterface(index)
            if (usbInterface.interfaceClass == UsbConstants.USB_CLASS_PRINTER &&
                usbInterface.findBulkOutEndpoint() != null
            ) {
                return usbInterface
            }
        }
        for (index in 0 until interfaceCount) {
            val usbInterface = getInterface(index)
            if (usbInterface.findBulkOutEndpoint() != null) {
                return usbInterface
            }
        }
        return null
    }

    private fun UsbInterface.findBulkOutEndpoint(): UsbEndpoint? {
        for (index in 0 until endpointCount) {
            val endpoint = getEndpoint(index)
            if (endpoint.direction == UsbConstants.USB_DIR_OUT &&
                endpoint.type == UsbConstants.USB_ENDPOINT_XFER_BULK
            ) {
                return endpoint
            }
        }
        return null
    }

    private fun List<UsbDevice>.describe(usbManager: UsbManager): String {
        if (isEmpty()) return "无"
        return take(3).joinToString("；") { it.describe(usbManager) }
    }

    private fun UsbDevice.describe(usbManager: UsbManager): String {
        val name = productName ?: deviceName
        val permission = if (usbManager.hasPermission(this)) "有权限" else "无权限"
        return "$name VID=${vendorId} PID=${productId} $permission"
    }

    companion object {
        private const val USB_WRITE_CHUNK_BYTES = 16 * 1024
        private const val USB_WRITE_TIMEOUT_MS = 10_000
    }
}

class PrintJobException(
    val code: PrintErrorCode,
    override val message: String,
) : IOException(message)

private class BrotherLaserRasterJobBuilder(
    private val context: Context,
) {
    fun pageCount(job: PendingPrintJob): Int {
        if (job.file.kind == FileKind.Image) return 1
        if (job.file.kind != FileKind.Pdf) {
            throw PrintJobException(PrintErrorCode.PRINT_FAILED, "当前测试版只支持 PDF 和图片打印。")
        }
        val descriptor = context.contentResolver.openFileDescriptor(Uri.parse(job.file.uri), "r")
            ?: throw PrintJobException(PrintErrorCode.PRINT_FAILED, "无法读取 PDF 文件。")
        return descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                renderer.pageCount.takeIf { it > 0 }
                    ?: throw PrintJobException(PrintErrorCode.PRINT_FAILED, "PDF 没有可打印页面。")
            }
        }
    }

    suspend fun build(job: PendingPrintJob, pageIndex: Int): ByteArray {
        val pageBitmap = renderPage(job, pageIndex)
        return try {
            ByteArrayOutputStream().use { out ->
                out.write(ByteArray(128))
                out.writeAscii("\u001B%-12345X@PJL\n")
                out.writeAscii("@PJL JOB NAME=\"${sanitizeJobName(job.file.name)}\"\n")
                writePage(out, pageBitmap, 1)
                out.writeAscii("\u001B%-12345X@PJL\n")
                out.writeAscii("@PJL EOJ NAME=\"${sanitizeJobName(job.file.name)}\"\n")
                out.writeAscii("\u001B%-12345X\n")
                out.toByteArray()
            }
        } finally {
            pageBitmap.recycle()
        }
    }

    private fun renderPage(job: PendingPrintJob, pageIndex: Int): Bitmap {
        val uri = Uri.parse(job.file.uri)
        return when (job.file.kind) {
            FileKind.Pdf -> renderPdfPage(uri, pageIndex)
            FileKind.Image -> renderImage(uri)
            else -> throw PrintJobException(
                PrintErrorCode.PRINT_FAILED,
                "当前测试版只支持 PDF 和图片打印。",
            )
        }
    }

    private fun renderPdfPage(uri: Uri, pageIndex: Int): Bitmap {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw PrintJobException(PrintErrorCode.PRINT_FAILED, "无法读取 PDF 文件。")
        return descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount <= 0) {
                    throw PrintJobException(PrintErrorCode.PRINT_FAILED, "PDF 没有可打印页面。")
                }
                renderer.openPage(pageIndex).use { page ->
                    val bitmap = createBlankPageBitmap()
                    val target = fitRect(page.width, page.height, PAGE_WIDTH_PX, PAGE_HEIGHT_PX)
                    page.render(bitmap, target, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                    bitmap
                }
            }
        }
    }

    private fun renderImage(uri: Uri): Bitmap {
        val source = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: throw PrintJobException(PrintErrorCode.PRINT_FAILED, "无法读取图片文件。")
        return try {
            val bitmap = createBlankPageBitmap()
            val target = fitRect(source.width, source.height, PAGE_WIDTH_PX, PAGE_HEIGHT_PX)
            Canvas(bitmap).drawBitmap(source, null, target, Paint(Paint.FILTER_BITMAP_FLAG))
            bitmap
        } finally {
            source.recycle()
        }
    }

    private fun createBlankPageBitmap(): Bitmap {
        return Bitmap.createBitmap(PAGE_WIDTH_PX, PAGE_HEIGHT_PX, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawColor(Color.WHITE)
        }
    }

    private fun fitRect(sourceWidth: Int, sourceHeight: Int, maxWidth: Int, maxHeight: Int): Rect {
        val scale = minOf(
            PRINTABLE_WIDTH_PX.toFloat() / sourceWidth.coerceAtLeast(1),
            PRINTABLE_HEIGHT_PX.toFloat() / sourceHeight.coerceAtLeast(1),
        )
        val width = (sourceWidth * scale).toInt().coerceAtLeast(1)
        val height = (sourceHeight * scale).toInt().coerceAtLeast(1)
        val left = (maxWidth - width) / 2
        val top = (maxHeight - height) / 2
        return Rect(left, top, left + width, top + height)
    }

    private suspend fun writePage(out: ByteArrayOutputStream, bitmap: Bitmap, copies: Int) {
        out.writeAscii("\u001B%-12345X@PJL\n")
        out.writeAscii("@PJL SET RAS1200MODE = FALSE\n")
        out.writeAscii("@PJL SET RESOLUTION = $DPI\n")
        out.writeAscii("@PJL SET ECONOMODE = OFF\n")
        out.writeAscii("@PJL SET SOURCETRAY = AUTO\n")
        out.writeAscii("@PJL SET MEDIATYPE = REGULAR\n")
        out.writeAscii("@PJL SET PAPER = A4\n")
        out.writeAscii("@PJL SET PAGEPROTECT = AUTO\n")
        out.writeAscii("@PJL SET ORIENTATION = PORTRAIT\n")
        out.writeAscii("@PJL ENTER LANGUAGE = PCL\n")
        out.writeAscii("\u001BE")
        out.writeAscii("\u001B&l${copies.coerceIn(1, 99)}X")
        out.writeAscii("\u001B*b1030m")

        val encoder = BrotherRasterEncoder(PAGE_WIDTH_PX)
        val row = IntArray(PAGE_WIDTH_PX)
        val block = RasterBlock()
        for (y in 0 until PAGE_HEIGHT_PX) {
            if (y > 0 && y % RASTER_BAND_LINES == 0) {
                coroutineContext.ensureActive()
                block.flush(out)
                encoder.reset()
            }
            bitmap.getPixels(row, 0, PAGE_WIDTH_PX, 0, y, PAGE_WIDTH_PX, 1)
            var line = encoder.encodeLine(row)
            if (!block.lineFits(line.size)) {
                block.flush(out)
                encoder.reset()
                line = encoder.encodeLine(row)
            }
            block.add(line)
        }
        block.flush(out)
        out.writeAscii("1030M\u000C")
    }

    private fun sanitizeJobName(name: String): String {
        return name.map { char ->
            if (char.code in 32..126 && char != '"' && char != '\\') char else ' '
        }.joinToString("").trim().ifBlank { "M7400 USB Print" }
    }

    private fun ByteArrayOutputStream.writeAscii(value: String) {
        write(value.toByteArray(StandardCharsets.US_ASCII))
    }

    companion object {
        private const val DPI = 300
        private const val PAGE_WIDTH_PX = 2480
        private const val PAGE_HEIGHT_PX = 3508
        private const val PAGE_MARGIN_PX = 90
        private const val PRINTABLE_WIDTH_PX = PAGE_WIDTH_PX - PAGE_MARGIN_PX * 2
        private const val PRINTABLE_HEIGHT_PX = PAGE_HEIGHT_PX - PAGE_MARGIN_PX * 2
        private const val RASTER_BAND_LINES = 64
    }
}

private class BrotherRasterEncoder(
    pageWidth: Int,
) {
    private val lineBytes = (pageWidth + 7) / 8
    private val previousLine = ByteArray(lineBytes)
    private val currentLine = ByteArray(lineBytes)

    fun reset() {
        previousLine.fill(0)
    }

    fun encodeLine(pixels: IntArray): ByteArray {
        currentLine.fill(0)
        for (x in pixels.indices) {
            if (isBlack(pixels[x])) {
                val byteIndex = x / 8
                val bit = 0x80 ushr (x % 8)
                currentLine[byteIndex] = (currentLine[byteIndex].toInt() or bit).toByte()
            }
        }

        val currentIsBlank = currentLine.all { it == 0.toByte() }
        val encoded = if (currentIsBlank) {
            byteArrayOf(0xFF.toByte())
        } else {
            encodeAgainstPrevious()
        }
        currentLine.copyInto(previousLine)
        return encoded
    }

    private fun encodeAgainstPrevious(): ByteArray {
        val lastDifferent = currentLine.indices.lastOrNull { currentLine[it] != previousLine[it] }
            ?: return byteArrayOf(0)
        val out = ByteArrayOutputStream()
        out.write(1)
        writeSubstitute(out, 0, currentLine, 0, lastDifferent + 1)
        return out.toByteArray()
    }

    private fun writeSubstitute(
        out: ByteArrayOutputStream,
        offset: Int,
        source: ByteArray,
        from: Int,
        to: Int,
    ) {
        val count = to - from - 1
        val offsetLow = minOf(offset, SUBSTITUTE_OFFSET_MAX)
        val countLow = minOf(count, SUBSTITUTE_COUNT_MAX)
        out.write((offsetLow shl 3) or countLow)
        writeOverflow(out, offset - SUBSTITUTE_OFFSET_MAX)
        writeOverflow(out, count - SUBSTITUTE_COUNT_MAX)
        out.write(source, from, to - from)
    }

    private fun writeOverflow(out: ByteArrayOutputStream, value: Int) {
        if (value < 0) return
        repeat(value / 255) {
            out.write(255)
        }
        out.write(value % 255)
    }

    private fun isBlack(color: Int): Boolean {
        val alpha = Color.alpha(color)
        if (alpha < 128) return false
        val red = Color.red(color)
        val green = Color.green(color)
        val blue = Color.blue(color)
        val luminance = (red * 299 + green * 587 + blue * 114) / 1000
        return luminance < 180
    }

    companion object {
        private const val SUBSTITUTE_OFFSET_MAX = 15
        private const val SUBSTITUTE_COUNT_MAX = 7
    }
}

private class RasterBlock {
    private val lines = mutableListOf<ByteArray>()
    private var byteCount = 0

    fun lineFits(size: Int): Boolean = lines.size < MAX_BLOCK_LINES && byteCount + size < MAX_BLOCK_BYTES

    fun add(line: ByteArray) {
        lines += line
        byteCount += line.size
    }

    fun flush(out: ByteArrayOutputStream) {
        if (byteCount == 0) return
        out.writeAscii("${byteCount + 2}w")
        out.write(0)
        out.write(lines.size)
        for (line in lines) {
            out.write(line)
        }
        lines.clear()
        byteCount = 0
    }

    private fun ByteArrayOutputStream.writeAscii(value: String) {
        write(value.toByteArray(StandardCharsets.US_ASCII))
    }

    companion object {
        private const val MAX_BLOCK_BYTES = 16_350
        private const val MAX_BLOCK_LINES = 255
    }
}
