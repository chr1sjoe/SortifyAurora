package com.sortify.aurora.convert

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.R

object PdfMerger {
    const val MAX_FILES = 10

    fun mergeToFile(context: Context, sources: List<Uri>, out: File) {
        require(sources.size in 2..MAX_FILES) { AppStrings.get(R.string.eng_merge_count, MAX_FILES) }
        val documents = ArrayList<PDDocument>()
        try {
            var totalPages = 0
            for (uri in sources) {
                val stream = context.contentResolver.openInputStream(uri) ?: error(AppStrings.get(R.string.eng_pdf_file_unopenable))
                val document = stream.use { PDDocument.load(it) }
                documents.add(document)
                totalPages += document.numberOfPages
                check(totalPages <= ConversionCatalog.MAX_PDF_PAGES) {
                    AppStrings.get(R.string.eng_merge_pages_exceeded, ConversionCatalog.MAX_PDF_PAGES)
                }
            }
            PDDocument().use { merged ->
                for (document in documents) {
                    for (page in document.pages) merged.importPage(page)
                }
                merged.save(out)
            }
        } finally {
            documents.forEach { it.close() }
        }
    }
}
