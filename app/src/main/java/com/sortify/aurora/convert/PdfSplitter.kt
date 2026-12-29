package com.sortify.aurora.convert

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.multipdf.Splitter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.R

object PdfSplitter {
    fun splitToZip(context: Context, source: Uri, out: File) {
        val input = context.contentResolver.openInputStream(source) ?: error(AppStrings.get(R.string.eng_pdf_unopenable))
        input.use { stream ->
            PDDocument.load(stream).use { document ->
                val pages = document.numberOfPages
                check(pages > 0) { AppStrings.get(R.string.eng_pdf_no_pages) }
                check(pages <= ConversionCatalog.MAX_PDF_PAGES) {
                    AppStrings.get(R.string.eng_pdf_too_many, pages, ConversionCatalog.MAX_PDF_PAGES)
                }
                val parts = Splitter().split(document)
                ZipOutputStream(FileOutputStream(out)).use { zip ->
                    parts.forEachIndexed { index, part ->
                        part.use { single ->
                            val temp = File.createTempFile("split_", ".pdf", context.cacheDir)
                            try {
                                single.save(temp)
                                zip.putNextEntry(ZipEntry("halaman-%03d.pdf".format(index + 1)))
                                temp.inputStream().use { it.copyTo(zip) }
                                zip.closeEntry()
                            } finally {
                                temp.delete()
                            }
                        }
                    }
                }
            }
        }
    }
}
