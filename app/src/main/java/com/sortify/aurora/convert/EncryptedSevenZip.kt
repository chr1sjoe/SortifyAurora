package com.sortify.aurora.convert

import com.sortify.aurora.R
import com.sortify.aurora.util.AppStrings
import net.sf.sevenzipjbinding.*
import net.sf.sevenzipjbinding.impl.OutItemFactory
import net.sf.sevenzipjbinding.impl.RandomAccessFileInStream
import net.sf.sevenzipjbinding.impl.RandomAccessFileOutStream
import java.io.File
import java.io.RandomAccessFile
import java.util.Date

data class ArchiveEntry(
    val file: File,
    val archivePath: String,
    val isDirectory: Boolean = file.isDirectory
)

object EncryptedSevenZip {
    fun create(entries: List<ArchiveEntry>, destArchive: File, password: String?, compressionLevel: Int = 5) {
        destArchive.delete()
        val opened = mutableListOf<RandomAccessFile>()
        RandomAccessFile(destArchive, "rw").use { rafOut ->
            val archive = SevenZip.openOutArchive7z()
            try {
                archive.setLevel(compressionLevel)
                archive.setSolid(true)
                if (password != null) enableHeaderEncryption(archive)
                archive.createArchive(
                    RandomAccessFileOutStream(rafOut),
                    entries.size,
                    EntryCallback(entries, password, opened)
                )
            } finally {
                opened.forEach { runCatching { it.close() } }
                runCatching { archive.close() }
            }
        }
    }

    private fun enableHeaderEncryption(archive: Any) {
        val method = archive.javaClass.methods.firstOrNull {
            it.name == "setHeaderEncryption" && it.parameterTypes.size == 1
        } ?: throw IllegalStateException(AppStrings.get(R.string.archive_header_unsupported))
        method.isAccessible = true
        method.invoke(archive, true)
    }

    private class EntryCallback(
        private val entries: List<ArchiveEntry>,
        private val password: String?,
        private val opened: MutableList<RandomAccessFile>
    ) : IOutCreateCallback<IOutItem7z>, ICryptoGetTextPassword {
        override fun setOperationResult(operationResultOk: Boolean) {}

        override fun setTotal(total: Long) {}

        override fun setCompleted(complete: Long) {}

        override fun getItemInformation(index: Int, outItemFactory: OutItemFactory<IOutItem7z>): IOutItem7z {
            val entry = entries[index]
            val item = outItemFactory.createOutItem()
            item.propertyPath = entry.archivePath
            item.propertyIsDir = entry.isDirectory
            item.propertyLastModificationTime = Date(entry.file.lastModified())
            if (!entry.isDirectory) item.dataSize = entry.file.length()
            return item
        }

        override fun getStream(index: Int): ISequentialInStream? {
            val entry = entries[index]
            if (entry.isDirectory) return null
            val input = RandomAccessFile(entry.file, "r")
            opened.add(input)
            return RandomAccessFileInStream(input)
        }

        override fun cryptoGetTextPassword(): String? = password
    }
}

fun collectEntriesFromDirectory(rootDir: File): List<ArchiveEntry> =
    rootDir.walkTopDown()
        .filter { it != rootDir }
        .map { file ->
            ArchiveEntry(
                file = file,
                archivePath = file.relativeTo(rootDir).path.replace("\\", "/"),
                isDirectory = file.isDirectory
            )
        }
        .toList()
