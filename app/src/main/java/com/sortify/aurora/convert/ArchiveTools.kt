package com.sortify.aurora.convert

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.R

data class ExtractOutcome(val folderName: String, val files: Int, val bytes: Long, val skipped: Int)

object ArchiveTools {
    fun zipSingle(context: Context, source: Uri, sourceName: String, out: File) {
        val input = context.contentResolver.openInputStream(source) ?: error(AppStrings.get(R.string.eng_source_file_unopenable))
        input.use { stream ->
            ZipOutputStream(FileOutputStream(out)).use { zip ->
                zip.putNextEntry(ZipEntry(sourceName.replace('\\', '_')))
                stream.copyTo(zip)
                zip.closeEntry()
            }
        }
    }

    internal fun safeRelativePath(name: String): String? {
        val normalized = name.replace('\\', '/')
        if (normalized.startsWith("/")) return null
        val parts = normalized.split('/').filter { it.isNotEmpty() && it != "." }
        if (parts.isEmpty() || parts.any { it == ".." }) return null
        return parts.joinToString("/")
    }

    fun zipFiles(files: List<File>, out: File) {
        java.util.zip.ZipOutputStream(out.outputStream().buffered()).use { zip ->
            files.forEach { file ->
                zip.putNextEntry(java.util.zip.ZipEntry(file.name))
                file.inputStream().use { input -> input.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }
}
