package com.sortify.aurora.privileged

import java.io.FileOutputStream
import java.io.FileInputStream
import android.os.ParcelFileDescriptor
import com.sortify.aurora.engine.FileTransfer
import com.sortify.aurora.engine.FolderTransfer
import com.sortify.aurora.engine.TransferResult
import java.io.File
import kotlin.system.exitProcess

class ShizukuFileService : IShizukuFileService.Stub() {
    override fun listDirectory(path: String): String? {
        val dir = allowed(path) ?: return null
        if (!dir.isDirectory) return null
        val children = dir.listFiles() ?: return null
        return children
            .sortedBy { it.name.lowercase() }
            .joinToString("\n") { child ->
                val name = child.name.replace('\t', ' ').replace('\n', ' ')
                val size = if (child.isDirectory) 0L else child.length()
                val kind = if (child.isDirectory) "d" else "f"
                "$name\t$size\t$kind"
            }
    }

    override fun copyFile(src: String, dst: String): Long {
        val from = allowed(src) ?: return -1L
        val to = allowed(dst) ?: return -1L
        if (from.isDirectory) return if (FolderTransfer.copy(from, to) == TransferResult.DONE) 0L else -1L
        return if (FileTransfer.copy(from, to) == TransferResult.DONE) to.length() else -1L
    }

    override fun moveFile(src: String, dst: String): Boolean {
        val from = allowed(src) ?: return false
        val to = allowed(dst) ?: return false
        if (from.isDirectory) return insideAppFolder(from) && FolderTransfer.move(from, to) == TransferResult.DONE
        return FileTransfer.move(from, to) == TransferResult.DONE
    }

    override fun makeDirectory(path: String): Boolean {
        val dir = allowed(path) ?: return false
        return dir.isDirectory || dir.mkdirs()
    }

    override fun deleteFile(path: String): Boolean {
        val file = allowed(path) ?: return false
        return file.isFile && file.delete()
    }

    override fun openRead(path: String): ParcelFileDescriptor? {
        val file = allowed(path) ?: return null
        if (!file.isFile) return null
        return runCatching { ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY) }.getOrNull()
    }

    override fun replaceFile(path: String, source: ParcelFileDescriptor): Boolean = source.use { pfd ->
        val target = allowed(path)?.takeIf { it.isFile } ?: return@use false
        var temp: File? = null
        try {
            val staging = File.createTempFile(".sortify-", ".tmp", target.parentFile).also { temp = it }
            FileInputStream(pfd.fileDescriptor).use { input ->
                FileOutputStream(staging).use { output ->
                    input.copyTo(output)
                    output.fd.sync()
                }
            }
            staging.renameTo(target)
        } catch (e: Exception) {
            false
        } finally {
            temp?.delete()
        }
    }

    override fun createFile(path: String): Boolean {
        val file = allowed(path) ?: return false
        return runCatching { file.createNewFile() }.getOrDefault(false)
    }

    override fun renameEntry(path: String, newName: String): Boolean {
        val from = allowed(path)?.takeIf { insideAppFolder(it) } ?: return false
        if (newName.isBlank() || '/' in newName || newName == "." || newName == "..") return false
        val to = File(from.parentFile, newName)
        return !to.exists() && from.renameTo(to)
    }

    override fun deleteTree(path: String): Array<String> {
        val dir = allowed(path) ?: return arrayOf(path)
        if (java.nio.file.Files.isSymbolicLink(File(path).toPath())) return arrayOf(path)
        return com.sortify.aurora.engine.FolderDelete.deleteReporting(dir).take(50).toTypedArray()
    }

    override fun deleteEmptyDirectory(path: String): Boolean {
        val dir = allowed(path)?.takeIf { insideAppFolder(it) } ?: return false
        return dir.isDirectory && dir.list()?.isEmpty() == true && dir.delete()
    }

    private fun insideAppFolder(file: File): Boolean =
        !Regex(".*/Android(/data|/obb|/media)?").matches(file.path)

    override fun destroy() {
        exitProcess(0)
    }

    private fun allowed(path: String): File? {
        val file = File(path).canonicalFile
        val inside = file.path.startsWith("/storage/") && file.path.count { it == '/' } >= 4
        return if (inside) file else null
    }
}
