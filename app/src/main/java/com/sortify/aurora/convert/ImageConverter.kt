package com.sortify.aurora.convert

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.R

object ImageConverter {
    private const val MAX_SIDE = 4096
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 36
    private const val PDF_RENDER_WIDTH = 1240

    fun decode(context: Context, uri: Uri, maxSide: Int = MAX_SIDE): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    fun encode(bitmap: Bitmap, target: TargetFormat, quality: Int, out: File) {
        val source = if (target == TargetFormat.JPG) flattenOnWhite(bitmap) else bitmap
        try {
            FileOutputStream(out).use { stream ->
                val ok = when (target) {
                    TargetFormat.JPG -> source.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), stream)
                    TargetFormat.PNG -> source.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    TargetFormat.WEBP -> source.compress(webpFormat(), quality.coerceIn(1, 100), stream)
                    else -> error(AppStrings.get(R.string.eng_not_image_format, target.label))
                }
                check(ok) { AppStrings.get(R.string.eng_encoder_rejected) }
            }
        } finally {
            if (source !== bitmap) source.recycle()
        }
    }

    fun imageToPdf(bitmap: Bitmap, out: File) {
        val doc = PdfDocument()
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
            val scale = min(
                (PAGE_W - 2 * MARGIN).toFloat() / bitmap.width,
                (PAGE_H - 2 * MARGIN).toFloat() / bitmap.height
            )
            val w = bitmap.width * scale
            val h = bitmap.height * scale
            val left = (PAGE_W - w) / 2f
            val top = (PAGE_H - h) / 2f
            page.canvas.drawBitmap(bitmap, null, RectF(left, top, left + w, top + h), null)
            doc.finishPage(page)
            FileOutputStream(out).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
    }

    fun textToPdf(text: String, out: File) {
        val doc = PdfDocument()
        try {
            val width = PAGE_W - 2 * MARGIN
            val usable = (PAGE_H - 2 * MARGIN).toFloat()
            val content = text.ifEmpty { " " }
            val paint = TextPaint().apply {
                color = Color.BLACK
                textSize = 11f
                isAntiAlias = true
            }
            val layout = StaticLayout.Builder.obtain(content, 0, content.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.2f)
                .setIncludePad(false)
                .build()
            val lines = layout.lineCount
            var pageNo = 1
            var line = 0
            do {
                val pageTop = layout.getLineTop(line).toFloat()
                var end = line
                while (end < lines && layout.getLineBottom(end) - pageTop <= usable) end++
                if (end == line) end = line + 1
                val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo++).create())
                val canvas = page.canvas
                canvas.save()
                canvas.translate(MARGIN.toFloat(), MARGIN - pageTop)
                canvas.clipRect(0f, pageTop, width.toFloat(), pageTop + usable)
                layout.draw(canvas)
                canvas.restore()
                doc.finishPage(page)
                line = end
            } while (line < lines)
            FileOutputStream(out).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
    }

    fun prepare(src: Bitmap, squareCrop: Boolean, maxSide: Int?): Bitmap {
        var current = src
        if (squareCrop && src.width != src.height) {
            val side = min(src.width, src.height)
            current = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        }
        if (maxSide != null) {
            val longest = max(current.width, current.height)
            if (longest > maxSide) {
                val scale = maxSide.toFloat() / longest
                val scaled = Bitmap.createScaledBitmap(
                    current,
                    (current.width * scale).roundToInt().coerceAtLeast(1),
                    (current.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
                if (current !== src) current.recycle()
                current = scaled
            }
        }
        return current
    }

    fun pdfPagesToZip(context: Context, source: Uri, out: File, quality: Int) {
        val descriptor = context.contentResolver.openFileDescriptor(source, "r") ?: error(AppStrings.get(R.string.eng_pdf_unopenable))
        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val pages = renderer.pageCount
                check(pages > 0) { AppStrings.get(R.string.eng_pdf_no_pages) }
                check(pages <= ConversionCatalog.MAX_PDF_PAGES) {
                    AppStrings.get(R.string.eng_pdf_too_many, pages, ConversionCatalog.MAX_PDF_PAGES)
                }
                ZipOutputStream(FileOutputStream(out)).use { zip ->
                    for (index in 0 until pages) {
                        renderer.openPage(index).use { page ->
                            val scale = PDF_RENDER_WIDTH.toFloat() / page.width
                            val bitmap = Bitmap.createBitmap(
                                PDF_RENDER_WIDTH,
                                (page.height * scale).roundToInt().coerceAtLeast(1),
                                Bitmap.Config.ARGB_8888
                            )
                            try {
                                bitmap.eraseColor(Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                zip.putNextEntry(ZipEntry("halaman-%03d.jpg".format(index + 1)))
                                check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), zip)) {
                                    AppStrings.get(R.string.eng_page_failed, index + 1)
                                }
                                zip.closeEntry()
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun flattenOnWhite(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(src, 0f, 0f, null)
        return out
    }

    @SuppressLint("NewApi")
    @Suppress("DEPRECATION")
    private fun webpFormat(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY
        else Bitmap.CompressFormat.WEBP
}
