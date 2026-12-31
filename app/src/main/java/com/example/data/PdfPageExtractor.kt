package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import kotlin.math.max

data class ExtractedPdfPayload(
    val fileName: String,
    val totalPages: Int,
    val renderedPages: Int,
    val bitmaps: List<Bitmap>,
)

/**
 * Renders PDF pages safely via Android's built-in PdfRenderer using a ContentResolver URI
 * obtained from the zero-permission system document picker (OpenDocument).
 */
object PdfPageExtractor {

    fun extractPages(
        context: Context,
        uri: Uri,
        maxPages: Int = 3,
        maxDimPx: Int = 1024,
    ): Result<ExtractedPdfPayload> = runCatching {
        val fileName = resolveDisplayName(context, uri)
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IllegalStateException("تعذر فتح ملف PDF المحدد.")

        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val total = renderer.pageCount
                if (total <= 0) throw IllegalStateException("ملف PDF لا يحتوي على صفحات.")
                val pagesToRender = total.coerceAtMost(maxPages.coerceIn(1, 4))
                val bitmaps = mutableListOf<Bitmap>()
                for (i in 0 until pagesToRender) {
                    renderer.openPage(i).use { page ->
                        val longest = max(page.width, page.height).coerceAtLeast(1)
                        val scale = (maxDimPx.toFloat() / longest.toFloat()).coerceAtMost(2.0f)
                        val outW = (page.width * scale).toInt().coerceAtLeast(200)
                        val outH = (page.height * scale).toInt().coerceAtLeast(200)
                        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bitmap)
                    }
                }
                ExtractedPdfPayload(
                    fileName = fileName,
                    totalPages = total,
                    renderedPages = bitmaps.size,
                    bitmaps = bitmaps,
                )
            }
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String =
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "مستند_PDF.pdf"
}
