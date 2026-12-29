package com.sortify.aurora.domain

object FileIdentifier {
    private val byExtension: Map<String, FileKind> = buildMap<String, FileKind> {
        fun add(category: Category, subfolder: String?, vararg extensions: String) {
            for (ext in extensions) put(ext, FileKind(category, subfolder))
        }
        add(Category.DOCUMENTS, "PDF", "pdf")
        add(Category.DOCUMENTS, "Word", "doc", "docx")
        add(Category.DOCUMENTS, "Excel", "xls", "xlsx")
        add(Category.DOCUMENTS, "PowerPoint", "ppt", "pptx")
        add(Category.DOCUMENTS, "Text", "txt")
        add(Category.DOCUMENTS, "CSV", "csv")
        add(Category.DOCUMENTS, "ODT", "odt")
        add(Category.IMAGES, "JPG", "jpg", "jpeg")
        add(Category.IMAGES, "PNG", "png")
        add(Category.IMAGES, "Others", "webp", "gif", "svg", "bmp", "heic", "tiff", "avif")
        add(Category.VIDEOS, null, "mp4", "mkv", "mov", "avi", "webm", "3gp")
        add(Category.AUDIO, null, "mp3", "wav", "flac", "aac", "ogg", "m4a", "opus")
        add(Category.ARCHIVES, null, "zip", "rar", "7z", "tar", "gz", "bz2", "xz")
        add(Category.APPLICATIONS, "APK", "apk", "xapk", "apks", "apkm")
        add(
            Category.PROGRAMMING, null,
            "html", "css", "js", "ts", "py", "java", "php", "c", "cpp", "json", "xml"
        )
    }

    fun identify(name: String, mime: String?, head: () -> ByteArray?): Identification {
        val ext = name.substringAfterLast('.', "").lowercase()
        byExtension[ext]?.let { return Identification(it, IdMethod.EXTENSION) }

        fromMime(mime.orEmpty().lowercase())?.let { return Identification(it, IdMethod.MIME) }

        head()?.let { bytes ->
            fromMagic(bytes)?.let { return Identification(it, IdMethod.MAGIC) }
        }
        return Identification(FileKind(Category.OTHERS), IdMethod.NONE)
    }

    private fun fromMime(mime: String): FileKind? = when (mime) {
        "application/pdf" -> FileKind(Category.DOCUMENTS, "PDF")
        "image/jpeg" -> FileKind(Category.IMAGES, "JPG")
        "image/png" -> FileKind(Category.IMAGES, "PNG")
        "text/csv" -> FileKind(Category.DOCUMENTS, "CSV")
        "application/vnd.android.package-archive" -> FileKind(Category.APPLICATIONS, "APK")
        "application/zip", "application/x-rar-compressed", "application/x-7z-compressed",
        "application/x-tar", "application/gzip" -> FileKind(Category.ARCHIVES)
        else -> when {
            mime.startsWith("image/") -> FileKind(Category.IMAGES, "Others")
            mime.startsWith("video/") -> FileKind(Category.VIDEOS)
            mime.startsWith("audio/") -> FileKind(Category.AUDIO)
            mime.startsWith("text/") -> FileKind(Category.DOCUMENTS, "Text")
            else -> null
        }
    }

    private fun fromMagic(h: ByteArray): FileKind? = when {
        h.hasText(0, "%PDF") -> FileKind(Category.DOCUMENTS, "PDF")
        h.hasBytes(0, 0x89, 0x50, 0x4E, 0x47) -> FileKind(Category.IMAGES, "PNG")
        h.hasBytes(0, 0xFF, 0xD8, 0xFF) -> FileKind(Category.IMAGES, "JPG")
        h.hasText(0, "GIF8") -> FileKind(Category.IMAGES, "Others")
        h.hasBytes(0, 0x50, 0x4B, 0x03, 0x04) -> FileKind(Category.ARCHIVES)
        h.hasText(0, "Rar!") -> FileKind(Category.ARCHIVES)
        h.hasBytes(0, 0x37, 0x7A, 0xBC, 0xAF) -> FileKind(Category.ARCHIVES)
        h.hasBytes(0, 0x1F, 0x8B) -> FileKind(Category.ARCHIVES)
        h.hasText(0, "OggS") || h.hasText(0, "fLaC") || h.hasText(0, "ID3") -> FileKind(Category.AUDIO)
        h.hasBytes(0, 0x1A, 0x45, 0xDF, 0xA3) -> FileKind(Category.VIDEOS)
        h.hasText(0, "RIFF") && h.hasText(8, "WAVE") -> FileKind(Category.AUDIO)
        h.hasText(0, "RIFF") && h.hasText(8, "AVI ") -> FileKind(Category.VIDEOS)
        h.hasText(4, "ftyp") -> when {
            h.hasText(8, "M4A ") -> FileKind(Category.AUDIO)
            h.hasText(8, "heic") || h.hasText(8, "heix") || h.hasText(8, "mif1") ->
                FileKind(Category.IMAGES, "Others")
            else -> FileKind(Category.VIDEOS)
        }
        else -> null
    }

    private fun ByteArray.hasBytes(offset: Int, vararg signature: Int): Boolean {
        if (size < offset + signature.size) return false
        return signature.indices.all { this[offset + it] == signature[it].toByte() }
    }

    private fun ByteArray.hasText(offset: Int, text: String): Boolean =
        hasBytes(offset, *text.map { it.code }.toIntArray())
}
