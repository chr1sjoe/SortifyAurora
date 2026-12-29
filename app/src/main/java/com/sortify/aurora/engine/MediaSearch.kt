package com.sortify.aurora.engine

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.sortify.aurora.domain.Category
import java.io.File

object MediaSearch {
    private const val LIMIT = 300

    fun query(context: Context, needle: String): List<IndexedFile> {
        if (needle.isBlank()) return emptyList()
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE
        )
        val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?"
        val args = arrayOf("%$needle%")
        val out = ArrayList<IndexedFile>()
        context.contentResolver.query(
            collection,
            projection,
            selection,
            args,
            "${MediaStore.Files.FileColumns.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
            while (cursor.moveToNext() && out.size < LIMIT) {
                val path = cursor.getString(dataCol) ?: continue
                val name = cursor.getString(nameCol) ?: continue
                out += IndexedFile(
                    locationId = -1L,
                    locationLabel = path.substringBeforeLast('/'),
                    uri = Uri.fromFile(File(path)).toString(),
                    name = name,
                    size = cursor.getLong(sizeCol),
                    category = categoryOf(name)
                )
            }
        }
        return out
    }

    fun categoryOf(name: String): Category =
        when (name.substringAfterLast('.', "").lowercase()) {
            "pdf", "doc", "docx", "txt", "rtf", "md", "odt", "xls", "xlsx", "ods",
            "ppt", "pptx", "odp", "csv" -> Category.DOCUMENTS
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg" -> Category.IMAGES
            "mp4", "mkv", "webm", "avi", "mov", "3gp", "m4v" -> Category.VIDEOS
            "mp3", "wav", "flac", "m4a", "ogg", "aac", "opus" -> Category.AUDIO
            "zip", "rar", "7z", "tar", "gz", "bz2", "xz" -> Category.ARCHIVES
            "apk", "apks", "xapk" -> Category.APPLICATIONS
            "kt", "java", "py", "js", "ts", "html", "css", "json", "xml", "c", "cpp", "h", "sh", "gradle" -> Category.PROGRAMMING
            else -> Category.OTHERS
        }
}
