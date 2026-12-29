package com.sortify.aurora.privileged

import java.io.FileOutputStream
import java.io.FileInputStream
import android.os.ParcelFileDescriptor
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
        if (!from.isFile || to.exists()) return -1L
        to.parentFile?.mkdirs()
        return try {
            from.inputStream().use { input -> to.outputStream().use { output -> input.copyTo(output) } }
            if (to.length() == from.length()) to.length() else {
                to.delete()
                -1L
            }
        } catch (e: Exception) {
            to.delete()
            -1L
        }
    }

    override fun moveFile(src: String, dst: String): Boolean {
        val from = allowed(src) ?: return false
        val copied = copyFile(src, dst)
        if (copied < 0) return false
        return from.delete()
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
