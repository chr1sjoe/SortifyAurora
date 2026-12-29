package com.sortify.aurora.convert

import android.net.Uri
import com.sortify.aurora.R
import com.sortify.aurora.SortifyApp
import com.sortify.aurora.util.AppStrings
import kotlinx.coroutines.CancellationException
import net.sf.sevenzipjbinding.*
import net.sf.sevenzipjbinding.impl.OutItemFactory
import net.sf.sevenzipjbinding.impl.RandomAccessFileInStream
import net.sf.sevenzipjbinding.impl.RandomAccessFileOutStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.Date

object SevenZipTools {
    data class LocalResult(val files: Int, val skipped: Int)

    fun extractToLocal(archive: File, destDir: File, password: String?, isCancelled: () -> Boolean): LocalResult =
        extractEntries(archive, destDir, password, null, isCancelled)

    fun extractEntryToLocal(archive: File, destDir: File, password: String?, index: Int, isCancelled: () -> Boolean): LocalResult =
        extractEntries(archive, destDir, password, intArrayOf(index), isCancelled)

    private fun extractEntries(
        archive: File,
        destDir: File,
        password: String?,
        indices: IntArray?,
        isCancelled: () -> Boolean
    ): LocalResult {
        var raf: RandomAccessFile? = null
        var inArchive: IInArchive? = null
        var current: FileOutputStream? = null
        var files = 0
        var skipped = 0
        var failure: String? = null
        var needsPassword = false
        try {
            raf = RandomAccessFile(archive, "r")
            val stream = RandomAccessFileInStream(raf)
            val arc: IInArchive = if (password.isNullOrEmpty()) {
                SevenZip.openInArchive(null, stream)
            } else {
                SevenZip.openInArchive(null, stream, password)
            }
            inArchive = arc

            arc.extract(indices, false, object : IArchiveExtractCallback, ICryptoGetTextPassword {
                override fun setTotal(total: Long) {}

                override fun setCompleted(complete: Long) {
                    if (isCancelled()) throw CancellationException("Dibatalkan")
                }

                override fun getStream(index: Int, extractAskMode: ExtractAskMode): ISequentialOutStream? {
                    if (isCancelled()) throw CancellationException("Dibatalkan")
                    closeCurrent()
                    if (extractAskMode != ExtractAskMode.EXTRACT) return null

                    val path = arc.getStringProperty(index, PropID.PATH) ?: "item_$index"
                    val isFolder = arc.getProperty(index, PropID.IS_FOLDER) as? Boolean ?: false
                    val rel = ArchiveTools.safeRelativePath(path)
                    if (rel == null) {
                        skipped++
                        return null
                    }
                    val target = File(destDir, rel)
                    if (!target.canonicalPath.startsWith(destDir.canonicalPath + File.separator)) {
                        skipped++
                        return null
                    }
                    if (isFolder) {
                        target.mkdirs()
                        return null
                    }
                    target.parentFile?.mkdirs()
                    current = FileOutputStream(target)
                    files++
                    return ISequentialOutStream { data ->
                        current?.write(data)
                        data.size
                    }
                }

                override fun prepareOperation(extractAskMode: ExtractAskMode) {}

                override fun setOperationResult(extractOperationResult: ExtractOperationResult) {
                    closeCurrent()
                    if (extractOperationResult != ExtractOperationResult.OK) {
                        failure = extractOperationResult.name
                    }
                }

                override fun cryptoGetTextPassword(): String {
                    needsPassword = true
                    return password ?: ""
                }

                private fun closeCurrent() {
                    runCatching { current?.close() }
                    current = null
                }
            })

            if (isCancelled()) throw CancellationException("Dibatalkan")
            failure?.let { throw SevenZipException(AppStrings.get(R.string.eng_archive_failed, it)) }
            if (needsPassword && password.isNullOrEmpty()) {
                throw SevenZipException(AppStrings.get(R.string.eng_password_needed))
            }
            return LocalResult(files, skipped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isCancelled()) throw CancellationException("Dibatalkan")
            throw e
        } finally {
            runCatching { current?.close() }
            runCatching { inArchive?.close() }
            runCatching { raf?.close() }
        }
    }

    data class ArchiveEntry(val index: Int, val path: String, val size: Long, val isFolder: Boolean)

    fun listEntries(archive: File, password: String?): List<ArchiveEntry> {
        var raf: RandomAccessFile? = null
        var inArchive: IInArchive? = null
        try {
            raf = RandomAccessFile(archive, "r")
            val stream = RandomAccessFileInStream(raf)
            val arc: IInArchive = if (password.isNullOrEmpty()) {
                SevenZip.openInArchive(null, stream)
            } else {
                SevenZip.openInArchive(null, stream, password)
            }
            inArchive = arc
            return (0 until arc.numberOfItems).map { index ->
                ArchiveEntry(
                    index = index,
                    path = arc.getStringProperty(index, PropID.PATH) ?: "item_$index",
                    size = (arc.getProperty(index, PropID.SIZE) as? Long) ?: 0L,
                    isFolder = (arc.getProperty(index, PropID.IS_FOLDER) as? Boolean) ?: false
                )
            }
        } finally {
            runCatching { inArchive?.close() }
            runCatching { raf?.close() }
        }
    }

    fun compressUri(app: SortifyApp, source: Uri, sourceName: String, out: File, isCancelled: () -> Boolean) {
        val stageDir = File(app.cacheDir, "stage_${System.currentTimeMillis()}")
        stageDir.mkdirs()
        try {
            val staged = File(stageDir, sourceName)
            val input = app.contentResolver.openInputStream(source) ?: error(AppStrings.get(R.string.eng_source_unopenable))
            input.use { raw -> FileOutputStream(staged).use { raw.copyTo(it) } }
            createSevenZip(listOf(staged), out, 5, null, isCancelled)
        } finally {
            stageDir.deleteRecursively()
        }
    }

    fun createSevenZip(sources: List<File>, out: File, level: Int, password: String?, isCancelled: () -> Boolean) {
        val items = mutableListOf<Pair<File, String>>()
        sources.forEach { collect(it, it.parentFile?.absolutePath ?: "", items) }
        val opened = mutableListOf<RandomAccessFile>()
        var raf: RandomAccessFile? = null
        var archive: IOutCreateArchive7z? = null
        try {
            val outFile = RandomAccessFile(out, "rw")
            raf = outFile
            val outStream = RandomAccessFileOutStream(outFile)
            val created = SevenZip.openOutArchive7z()
            archive = created
            created.setLevel(level)
            created.setSolid(true)
            created.createArchive(outStream, items.size, object : IOutCreateCallback<IOutItem7z>, ICryptoGetTextPassword {
                override fun setOperationResult(operationResultOk: Boolean) {}

                override fun setTotal(total: Long) {}

                override fun setCompleted(complete: Long) {
                    if (isCancelled()) throw CancellationException("Dibatalkan")
                }

                override fun getItemInformation(index: Int, outItemFactory: OutItemFactory<IOutItem7z>): IOutItem7z {
                    val (file, archivePath) = items[index]
                    val item = outItemFactory.createOutItem()
                    item.propertyPath = archivePath
                    item.propertyIsDir = file.isDirectory
                    item.propertyLastModificationTime = Date(file.lastModified())
                    if (!file.isDirectory) item.dataSize = file.length()
                    return item
                }

                override fun getStream(index: Int): ISequentialInStream? {
                    val (file, _) = items[index]
                    if (file.isDirectory) return null
                    val input = RandomAccessFile(file, "r")
                    opened.add(input)
                    return RandomAccessFileInStream(input)
                }

                override fun cryptoGetTextPassword(): String? = password
            })
        } finally {
            opened.forEach { runCatching { it.close() } }
            runCatching { archive?.close() }
            runCatching { raf?.close() }
        }
    }

    private fun collect(file: File, basePath: String, result: MutableList<Pair<File, String>>) {
        val rel = file.absolutePath.removePrefix(basePath).trimStart(File.separatorChar).replace(File.separatorChar, '/')
        result.add(file to rel)
        if (file.isDirectory) {
            file.listFiles()?.sortedBy { it.name }?.forEach { collect(it, basePath, result) }
        }
    }
}
