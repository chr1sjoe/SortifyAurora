package com.sortify.aurora.fs

import java.io.InputStream
import android.os.ParcelFileDescriptor
import android.os.Build
import android.os.Environment
import com.sortify.aurora.privileged.PrivilegedAccess
import com.sortify.aurora.privileged.PrivilegedAccessProvider
import com.sortify.aurora.privileged.ShizukuState
import java.io.File

object PathAccess {
    private val privileged: PrivilegedAccess by lazy { PrivilegedAccessProvider.create() }

    fun resolve(path: String): String? {
        val canonical = runCatching { File(path).canonicalPath }.getOrNull() ?: return null
        return canonical.takeIf { StoragePaths.isAllowed(it) }
    }

    private fun useRoot(): Boolean = privileged.shizukuState() != ShizukuState.READY && privileged.rootReady()

    fun isPrivilegedFolder(path: String): Boolean {
        val p = runCatching { File(path).canonicalPath }.getOrNull() ?: return false
        return StoragePaths.isRestricted(p)
    }

    fun canObserve(path: String): Boolean {
        val p = runCatching { File(path).canonicalPath }.getOrNull() ?: return false
        return hasDirectAccess() && !StoragePaths.isRestricted(p)
    }

    private fun needsPrivileged(p: String): Boolean =
        StoragePaths.isRestricted(p) || (!hasDirectAccess() && privileged.shizukuState() == ShizukuState.READY)

    fun hasDirectAccess(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

    fun list(path: String): List<FsEntry>? {
        val p = resolve(path) ?: return null
        if (needsPrivileged(p)) {
            return (if (useRoot()) privileged.listWithRoot(p) else privileged.listWithShizuku(p))?.let { parseListing(p, it) }?.sortedBy { it.name.lowercase() }
        }
        if (!hasDirectAccess()) return null
        return File(p).listFiles()
            ?.map { f -> FsEntry(f.path, f.name, if (f.isDirectory) 0L else f.length(), f.isDirectory, f.lastModified()) }
            ?.sortedBy { it.name.lowercase() }
    }

    fun browse(path: String): List<FsEntry>? {
        val canonical = runCatching { File(path).canonicalPath }.getOrNull() ?: return null
        if (StoragePaths.relativeToVolume(canonical) == null) return null
        if (needsPrivileged(canonical)) {
            return (if (useRoot()) privileged.listWithRoot(canonical) else privileged.listWithShizuku(canonical))?.let { parseListing(canonical, it) }
                ?.sortedBy { it.name.lowercase() }
        }
        if (!hasDirectAccess()) return null
        return File(canonical).listFiles()
            ?.map { f -> FsEntry(f.path, f.name, if (f.isDirectory) 0L else f.length(), f.isDirectory, f.lastModified()) }
            ?.sortedBy { it.name.lowercase() }
    }

    fun readHead(path: String, bytes: Int = 4096): ByteArray? {
        val p = resolve(path) ?: return null
        if (StoragePaths.isRestricted(p) || !hasDirectAccess()) return null
        return runCatching {
            File(p).inputStream().use { input ->
                val buffer = ByteArray(bytes)
                val read = input.read(buffer)
                buffer.copyOf(if (read > 0) read else 0)
            }
        }.getOrNull()
    }

    fun openStream(path: String): InputStream? {
        val p = resolve(path) ?: return null
        if (needsPrivileged(p)) {
            return privileged.openReadWithShizuku(p)?.let { ParcelFileDescriptor.AutoCloseInputStream(it) }
        }
        if (!hasDirectAccess()) return null
        return runCatching { File(p).inputStream() }.getOrNull()
    }

    fun stage(path: String, cacheDir: File): File? = runCatching {
        val input = openStream(path) ?: return@runCatching null
        val dir = File(cacheDir, "staged").apply { deleteRecursively(); mkdirs() }
        File(dir, File(path).name).also { out -> input.use { i -> out.outputStream().use { i.copyTo(it) } } }
    }.getOrNull()

    fun createFile(path: String): Boolean {
        val p = resolve(path) ?: return false
        if (needsPrivileged(p)) return privileged.createFileWithShizuku(p)
        if (!hasDirectAccess()) return false
        return runCatching { File(p).createNewFile() }.getOrDefault(false)
    }

    fun write(path: String, bytes: ByteArray, cacheDir: File): Boolean = runCatching {
        val p = resolve(path) ?: return@runCatching false
        val privilegedPath = needsPrivileged(p)
        if (!privilegedPath && !hasDirectAccess()) return@runCatching false
        val parent = if (privilegedPath) cacheDir else File(p).parentFile ?: return@runCatching false
        val temp = File.createTempFile(".sortify-", ".tmp", parent)
        try {
            temp.writeBytes(bytes)
            if (privilegedPath) {
                ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY)
                    .use { privileged.replaceWithShizuku(p, it) }
            } else {
                File(p).isFile && temp.renameTo(File(p))
            }
        } finally {
            temp.delete()
        }
    }.getOrDefault(false)

    fun mkdirs(path: String): Boolean {
        val p = resolve(path) ?: return false
        if (needsPrivileged(p)) return (if (useRoot()) privileged.makeDirWithRoot(p) else privileged.makeDirWithShizuku(p))
        if (!hasDirectAccess()) return false
        val dir = File(p)
        return dir.isDirectory || dir.mkdirs()
    }

    fun delete(path: String): Boolean {
        val p = resolve(path) ?: return false
        if (needsPrivileged(p)) return (if (useRoot()) privileged.deleteWithRoot(p) else privileged.deleteWithShizuku(p))
        if (!hasDirectAccess()) return false
        val file = File(p)
        return file.isFile && file.delete()
    }

    fun renameDir(path: String, newName: String): Boolean {
        val source = resolve(path) ?: return false
        if (StoragePaths.isRestricted(source)) return privileged.renameWithShizuku(source, newName)
        if (!hasDirectAccess()) return false
        val from = File(source)
        if (!from.isDirectory) return false
        val parent = from.parentFile ?: return false
        val target = File(parent, newName)
        if (target.exists()) return false
        return from.renameTo(target)
    }

    fun copyDir(path: String, targetDir: String): Boolean {
        val source = resolve(path) ?: return false
        val destParent = resolve(targetDir) ?: return false
        if (!allowedFolderOp(source, destParent)) return false
        val src = File(source)
        val dst = File(destParent, src.name)
        if (dst.exists()) return false
        if (dst.canonicalPath.startsWith(src.canonicalPath + File.separator)) return false
        val ok = copyTree(src, dst)
        if (!ok) dst.deleteRecursively()
        return ok
    }

    private fun copyTree(src: File, dst: File): Boolean {
        if (!dst.mkdirs()) return false
        val children = src.listFiles() ?: return false
        for (child in children) {
            val target = File(dst, child.name)
            val ok = if (child.isDirectory) copyTree(child, target) else copy(child.path, target.path)
            if (!ok) return false
        }
        return true
    }

        private fun allowedFolderOp(source: String, destParent: String): Boolean {
        if (StoragePaths.isRestricted(source) || StoragePaths.isRestricted(destParent)) return false
        if (!hasDirectAccess()) return false
        return File(source).isDirectory && File(destParent).isDirectory
    }

    fun deleteEmptyDir(path: String): Boolean {
        val p = resolve(path) ?: return false
        if (StoragePaths.isRestricted(p)) return privileged.deleteEmptyDirWithShizuku(p)
        if (!hasDirectAccess()) return false
        val dir = File(p)
        return dir.isDirectory && dir.list()?.isEmpty() == true && dir.delete()
    }

    fun copy(src: String, dst: String): Boolean {
        val s = resolve(src) ?: return false
        val d = resolve(dst) ?: return false
        if (needsPrivileged(s) || needsPrivileged(d)) return (if (useRoot()) privileged.copyWithRoot(s, d) else privileged.copyWithShizuku(s, d))
        if (!hasDirectAccess()) return false
        val from = File(s)
        val to = File(d)
        if (!from.isFile || to.exists()) return false
        to.parentFile?.mkdirs()
        return try {
            from.inputStream().use { input -> to.outputStream().use { output -> input.copyTo(output) } }
            val ok = to.length() == from.length()
            if (!ok) to.delete() else to.setLastModified(from.lastModified())
            ok
        } catch (e: Exception) {
            to.delete()
            false
        }
    }

    fun move(src: String, dst: String): Boolean {
        val s = resolve(src) ?: return false
        val d = resolve(dst) ?: return false
        if (needsPrivileged(s) || needsPrivileged(d)) return (if (useRoot()) privileged.moveWithRoot(s, d) else privileged.moveWithShizuku(s, d))
        return copy(s, d) && File(s).delete()
    }
}
