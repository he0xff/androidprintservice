package com.example.m7400usbprint.data

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.m7400usbprint.model.FileKind
import com.example.m7400usbprint.model.SelectedFile
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

object FileMetadataReader {
    fun read(context: Context, uri: Uri): SelectedFile {
        val resolver = context.contentResolver
        val displayName = resolver.queryDisplayName(uri) ?: "未命名文件"
        val sizeBytes = resolver.querySize(uri)
        val mimeType = resolver.getType(uri) ?: inferMimeType(displayName)
        val kind = detectKind(displayName, mimeType)
        val pageCount = when (kind) {
            FileKind.Pdf -> resolver.readPdfPageCount(uri)
            FileKind.Image -> 1
            else -> null
        }

        return SelectedFile(
            uri = uri.toString(),
            name = displayName,
            mimeType = mimeType,
            sizeLabel = formatSize(sizeBytes),
            pageCount = pageCount,
            kind = kind,
        )
    }

    private fun ContentResolver.queryDisplayName(uri: Uri): String? =
        queryOpenableColumn(uri, OpenableColumns.DISPLAY_NAME)?.takeIf { it.isNotBlank() }

    private fun ContentResolver.querySize(uri: Uri): Long? =
        queryOpenableColumn(uri, OpenableColumns.SIZE)?.toLongOrNull()

    private fun ContentResolver.queryOpenableColumn(uri: Uri, column: String): String? {
        return query(uri, null, null, null, null)?.use { cursor ->
            cursor.readString(column)
        }
    }

    private fun Cursor.readString(column: String): String? {
        if (!moveToFirst()) return null
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getString(index) else null
    }

    private fun ContentResolver.readPdfPageCount(uri: Uri): Int? {
        return runCatching {
            openFileDescriptor(uri, "r")?.use { descriptor ->
                PdfRenderer(descriptor).use { renderer -> renderer.pageCount }
            }
        }.getOrNull()
    }

    private fun detectKind(name: String, mimeType: String): FileKind {
        val normalizedName = name.lowercase(Locale.ROOT)
        val normalizedMime = mimeType.lowercase(Locale.ROOT)
        return when {
            normalizedMime == "application/pdf" || normalizedName.endsWith(".pdf") -> FileKind.Pdf
            normalizedMime.startsWith("image/") -> FileKind.Image
            normalizedMime == "application/msword" ||
                normalizedMime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ||
                normalizedName.endsWith(".doc") ||
                normalizedName.endsWith(".docx") -> FileKind.Word
            else -> FileKind.Unknown
        }
    }

    private fun inferMimeType(name: String): String {
        val lowerName = name.lowercase(Locale.ROOT)
        return when {
            lowerName.endsWith(".pdf") -> "application/pdf"
            lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") -> "image/jpeg"
            lowerName.endsWith(".png") -> "image/png"
            lowerName.endsWith(".webp") -> "image/webp"
            lowerName.endsWith(".doc") -> "application/msword"
            lowerName.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            else -> "application/octet-stream"
        }
    }

    private fun formatSize(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return "大小未知"
        val units = listOf("B", "KB", "MB", "GB")
        val digitGroups = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups)
        return if (digitGroups == 0) {
            "${bytes} B"
        } else {
            String.format(Locale.ROOT, "%.2f %s", value, units[digitGroups])
        }
    }
}
