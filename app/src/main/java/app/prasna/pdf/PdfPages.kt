package app.prasna.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.ByteArrayOutputStream
import java.io.Closeable

/** Renders PDF pages to JPEG for Claude to read (works for scanned books and any script). */
class PdfPages(context: Context, uri: Uri) : Closeable {
    private val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r")
        ?: throw IllegalArgumentException("Cannot open the PDF")
    private val renderer = PdfRenderer(pfd)

    val count: Int get() = renderer.pageCount

    /** 1-based page to JPEG, long side about [maxSide] px (Claude reads up to ~1568 px well). */
    fun jpeg(pageNumber: Int, maxSide: Int = 1400, quality: Int = 78): ByteArray {
        renderer.openPage(pageNumber - 1).use { page ->
            val scale = maxSide.toFloat() / maxOf(page.width, page.height)
            val w = (page.width * scale).toInt().coerceAtLeast(1)
            val h = (page.height * scale).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            try {
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
                return out.toByteArray()
            } finally {
                bmp.recycle()
            }
        }
    }

    override fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }
}
