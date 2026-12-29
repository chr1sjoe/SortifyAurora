package com.sortify.aurora.convert

import android.net.Uri
import com.sortify.aurora.R
import com.sortify.aurora.SortifyApp
import com.sortify.aurora.domain.OrganizePlanner
import com.sortify.aurora.util.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ConversionResult(val savedName: String, val bytes: Long)

data class ConvertOptions(val maxSide: Int? = null, val squareCrop: Boolean = false)

class ConverterRunner(private val app: SortifyApp) {
    suspend fun run(
        source: Uri,
        sourceName: String,
        target: TargetFormat,
        quality: Int,
        outputDir: File,
        options: ConvertOptions = ConvertOptions()
    ): ConversionResult {
        require(target != TargetFormat.EXTRACT) { AppStrings.get(R.string.eng_use_extract) }
        val temp = File(app.cacheDir, "conv_${System.currentTimeMillis()}.${target.ext}")
        try {
            produce(source, sourceName, target, quality, temp, options)
            check(temp.length() > 0) { AppStrings.get(R.string.eng_convert_empty) }
            val base = sourceName.substringBeforeLast('.', sourceName)
            val dest = uniqueTarget(outputDir, "$base.${target.ext}")
            withContext(Dispatchers.IO) { copyInto(temp, dest) }
            return ConversionResult(dest.name, temp.length())
        } finally {
            temp.delete()
        }
    }

    suspend fun merge(sources: List<Uri>, outputDir: File): ConversionResult {
        val temp = File(app.cacheDir, "merge_${System.currentTimeMillis()}.pdf")
        try {
            withContext(Dispatchers.IO) { PdfMerger.mergeToFile(app, sources, temp) }
            check(temp.length() > 0) { AppStrings.get(R.string.eng_merge_empty) }
            val dest = uniqueTarget(outputDir, "Gabungan.pdf")
            withContext(Dispatchers.IO) { copyInto(temp, dest) }
            return ConversionResult(dest.name, temp.length())
        } finally {
            temp.delete()
        }
    }

    suspend fun extract(source: Uri, sourceName: String, outputDir: File): ExtractOutcome {
        val job = currentCoroutineContext()[Job]
        return withContext(Dispatchers.IO) {
            val base = sourceName.substringBeforeLast('.', sourceName)
            val ext = sourceName.substringAfterLast('.', "bin")
            val staged = File(app.cacheDir, "extract_${System.currentTimeMillis()}.$ext")
            val dest = uniqueDir(outputDir, base)
            try {
                val input = app.contentResolver.openInputStream(source)
                    ?: error(AppStrings.get(R.string.eng_source_unopenable))
                input.use { raw -> FileOutputStream(staged).use { raw.copyTo(it) } }
                val result = SevenZipTools.extractToLocal(staged, dest, null) { job?.isActive == false }
                val bytes = dest.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                ExtractOutcome(dest.name, result.files, bytes, result.skipped)
            } catch (e: Exception) {
                dest.deleteRecursively()
                throw e
            } finally {
                staged.delete()
            }
        }
    }

    private suspend fun produce(
        source: Uri,
        sourceName: String,
        target: TargetFormat,
        quality: Int,
        out: File,
        options: ConvertOptions
    ) {
        when (target) {
            TargetFormat.JPG, TargetFormat.PNG, TargetFormat.WEBP -> withContext(Dispatchers.IO) {
                val decoded = ImageConverter.decode(app, source) ?: error(AppStrings.get(R.string.eng_image_unreadable))
                val bitmap = ImageConverter.prepare(decoded, options.squareCrop, options.maxSide)
                try {
                    ImageConverter.encode(bitmap, target, quality, out)
                } finally {
                    if (bitmap !== decoded) bitmap.recycle()
                    decoded.recycle()
                }
            }
            TargetFormat.PDF -> withContext(Dispatchers.IO) {
                if (ConversionCatalog.sourceKind(sourceName) == SourceKind.TEXT) {
                    val stream = app.contentResolver.openInputStream(source) ?: error(AppStrings.get(R.string.eng_text_unopenable))
                    val text = stream.bufferedReader().use { it.readText() }
                    ImageConverter.textToPdf(text.take(MAX_TEXT_CHARS), out)
                } else {
                    val decoded = ImageConverter.decode(app, source) ?: error(AppStrings.get(R.string.eng_image_unreadable))
                    val bitmap = ImageConverter.prepare(decoded, options.squareCrop, options.maxSide)
                    try {
                        ImageConverter.imageToPdf(bitmap, out)
                    } finally {
                        if (bitmap !== decoded) bitmap.recycle()
                        decoded.recycle()
                    }
                }
            }
            TargetFormat.PDF_IMAGES -> withContext(Dispatchers.IO) { ImageConverter.pdfPagesToZip(app, source, out, quality) }
            TargetFormat.PDF_SPLIT -> withContext(Dispatchers.IO) { PdfSplitter.splitToZip(app, source, out) }
            TargetFormat.M4A -> withContext(Dispatchers.IO) { WavToM4a.convert(app, source, out) }
            TargetFormat.MP4_720 -> withContext(Dispatchers.Main) { VideoTranscoder.transcode(app, source, 720, out) }
            TargetFormat.MP4_480 -> withContext(Dispatchers.Main) { VideoTranscoder.transcode(app, source, 480, out) }
            TargetFormat.SEVEN_Z -> {
                val job = currentCoroutineContext()[Job]
                withContext(Dispatchers.IO) {
                    SevenZipTools.compressUri(app, source, sourceName, out) { job?.isActive == false }
                }
            }
            TargetFormat.ZIP -> withContext(Dispatchers.IO) { ArchiveTools.zipSingle(app, source, sourceName, out) }
            TargetFormat.EXTRACT -> error(AppStrings.get(R.string.eng_extract_no_temp))
            TargetFormat.MERGE -> error(AppStrings.get(R.string.eng_use_merge))
        }
    }

    private companion object {
        const val MAX_TEXT_CHARS = 200_000
    }

    suspend fun combine(
        items: List<Pair<Uri, String>>,
        archive: TargetFormat,
        outputDir: File,
        level: Int = 5,
        password: String? = null
    ): String =
        withContext(Dispatchers.IO) {
            require(archive == TargetFormat.ZIP || archive == TargetFormat.SEVEN_Z) {
                AppStrings.get(R.string.combine_unsupported)
            }
            val stamp = System.currentTimeMillis()
            val stage = File(app.cacheDir, "combine_$stamp")
            val out = File(app.cacheDir, "combine_$stamp.${archive.ext}")
            stage.mkdirs()
            try {
                val used = HashSet<String>()
                val staged = items.map { (uri, name) ->
                    val file = File(stage, uniqueStageName(name, used))
                    val input = app.contentResolver.openInputStream(uri)
                        ?: error(AppStrings.get(R.string.eng_source_unopenable))
                    input.use { raw -> FileOutputStream(file).use { raw.copyTo(it) } }
                    file
                }
                if (archive == TargetFormat.ZIP) {
                    if (password.isNullOrEmpty()) ArchiveTools.zipFiles(staged, out)
                    else EncryptedZip.create(staged, out, level, password)
                } else {
                    if (password.isNullOrEmpty()) {
                        SevenZipTools.createSevenZip(staged, out, level, null) { false }
                    } else {
                        EncryptedSevenZip.create(staged.map { ArchiveEntry(it, it.name) }, out, password, level)
                    }
                }
                val dest = uniqueTarget(outputDir, "gabungan_$stamp.${archive.ext}")
                copyInto(out, dest)
                dest.name
            } finally {
                stage.deleteRecursively()
                out.delete()
            }
        }

    private fun uniqueTarget(dir: File, name: String): File {
        dir.mkdirs()
        val taken = dir.list()?.map { it.lowercase() }?.toSet() ?: emptySet()
        return File(dir, OrganizePlanner.uniqueName(name, taken))
    }

    private fun uniqueDir(dir: File, name: String): File =
        uniqueTarget(dir, name).also { it.mkdirs() }

    private fun copyInto(from: File, to: File) {
        try {
            from.inputStream().use { input -> to.outputStream().use { input.copyTo(it) } }
            check(to.length() == from.length()) { AppStrings.get(R.string.eng_result_size_mismatch) }
        } catch (e: Exception) {
            to.delete()
            throw e
        }
    }

    private fun uniqueStageName(name: String, used: MutableSet<String>): String {
        if (used.add(name.lowercase())) return name
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
        var n = 2
        while (true) {
            val candidate = "$base ($n)$ext"
            if (used.add(candidate.lowercase())) return candidate
            n++
        }
    }
}
