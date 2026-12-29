package com.sortify.aurora.convert

import com.sortify.aurora.R
import com.sortify.aurora.util.AppStrings

enum class SourceKind { IMAGE, TEXT, AUDIO, VIDEO, ARCHIVE, PDF, UNSUPPORTED }

enum class TargetFormat(val labelRes: Int, val ext: String, val mime: String) {
    JPG(R.string.fmt_jpg, "jpg", "image/jpeg"),
    PNG(R.string.fmt_png, "png", "image/png"),
    WEBP(R.string.fmt_webp, "webp", "image/webp"),
    PDF(R.string.fmt_pdf, "pdf", "application/pdf"),
    M4A(R.string.fmt_m4a, "m4a", "audio/mp4"),
    MP4_720(R.string.fmt_mp4_720, "mp4", "video/mp4"),
    MP4_480(R.string.fmt_mp4_480, "mp4", "video/mp4"),
    ZIP(R.string.fmt_zip, "zip", "application/zip"),
    PDF_IMAGES(R.string.fmt_pdf_images, "zip", "application/zip"),
    PDF_SPLIT(R.string.fmt_pdf_split, "zip", "application/zip"),
    MERGE(R.string.fmt_merge, "pdf", "application/pdf"),
    SEVEN_Z(R.string.fmt_7z, "7z", "application/x-7z-compressed"),
    EXTRACT(R.string.fmt_extract, "", "");

    val label: String get() = AppStrings.get(labelRes)
}

object ConversionCatalog {
    const val MAX_PDF_PAGES = 200

    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp")

    fun extensionOf(name: String): String = name.substringAfterLast('.', "").lowercase()

    fun sourceKind(name: String): SourceKind {
        val ext = extensionOf(name)
        return when {
            ext in imageExtensions -> SourceKind.IMAGE
            ext == "txt" -> SourceKind.TEXT
            ext == "wav" -> SourceKind.AUDIO
            ext == "mp4" -> SourceKind.VIDEO
            ext == "zip" || ext in ArchiveFormats.SEVEN_ZIP_EXTENSIONS -> SourceKind.ARCHIVE
            ext == "pdf" -> SourceKind.PDF
            else -> SourceKind.UNSUPPORTED
        }
    }

    fun targetsFor(name: String): List<TargetFormat> {
        val ext = extensionOf(name)
        val specific: List<TargetFormat> = when (sourceKind(name)) {
            SourceKind.IMAGE -> listOf(TargetFormat.JPG, TargetFormat.PNG, TargetFormat.WEBP, TargetFormat.PDF)
                .filter { target ->
                    when (target) {
                        TargetFormat.JPG -> ext != "jpg" && ext != "jpeg"
                        TargetFormat.PNG -> ext != "png"
                        TargetFormat.WEBP -> ext != "webp"
                        else -> true
                    }
                }
            SourceKind.TEXT -> listOf(TargetFormat.PDF)
            SourceKind.AUDIO -> listOf(TargetFormat.M4A)
            SourceKind.VIDEO -> listOf(TargetFormat.MP4_720, TargetFormat.MP4_480)
            SourceKind.ARCHIVE -> listOf(TargetFormat.EXTRACT)
            SourceKind.PDF -> listOf(TargetFormat.PDF_IMAGES, TargetFormat.PDF_SPLIT)
            SourceKind.UNSUPPORTED -> emptyList()
        }
        val isArchive = ext == "zip" || ext in ArchiveFormats.SEVEN_ZIP_EXTENSIONS
        return if (isArchive) specific else specific + listOf(TargetFormat.ZIP, TargetFormat.SEVEN_Z)
    }

    fun unsupportedNotes(): List<String> = listOf(
        AppStrings.get(R.string.note_docx),
        AppStrings.get(R.string.note_html),
        AppStrings.get(R.string.note_wav_mp3_flac),
        AppStrings.get(R.string.note_m4a_wav),
        AppStrings.get(R.string.note_rar_7z),
        AppStrings.get(R.string.note_zip_no_limit),
        AppStrings.get(R.string.note_video),
        AppStrings.get(R.string.note_pdf_limit, MAX_PDF_PAGES)
    )
}
