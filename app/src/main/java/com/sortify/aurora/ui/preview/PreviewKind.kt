package com.sortify.aurora.ui.preview

enum class PreviewKind { IMAGE, PDF, TEXT, VIDEO, AUDIO, ARCHIVE, UNSUPPORTED }

private val IMAGE_EXT = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
private val TEXT_EXT = setOf(
    "txt", "md", "log", "csv", "json", "xml", "html", "htm", "css", "js", "kt", "kts", "java", "py", "sh",
    "yml", "yaml", "toml", "ini", "cfg", "conf", "gradle", "properties", "c", "cpp", "h", "rs", "go", "ts", "sql"
)
private val VIDEO_EXT = setOf("mp4", "mkv", "webm", "3gp", "mov")
private val AUDIO_EXT = setOf("mp3", "m4a", "aac", "ogg", "oga", "wav", "flac", "opus")
private val ARCHIVE_EXT = setOf("zip", "apk", "7z", "rar", "tar", "gz", "tgz")

fun previewKindOf(name: String): PreviewKind {
    val ext = name.substringAfterLast('.', "").lowercase()
    return when (ext) {
        in IMAGE_EXT -> PreviewKind.IMAGE
        "pdf" -> PreviewKind.PDF
        in TEXT_EXT -> PreviewKind.TEXT
        in VIDEO_EXT -> PreviewKind.VIDEO
        in AUDIO_EXT -> PreviewKind.AUDIO
        in ARCHIVE_EXT -> PreviewKind.ARCHIVE
        else -> PreviewKind.UNSUPPORTED
    }
}
