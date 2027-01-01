package com.sortify.aurora.fs

import com.sortify.aurora.engine.AppLog
import com.sortify.aurora.engine.FileTransfer
import com.sortify.aurora.engine.SafeFiles
import com.sortify.aurora.engine.FolderDelete
import com.sortify.aurora.engine.FolderTransfer
import com.sortify.aurora.engine.TransferResult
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
        return File(p).listFiles { f -> f.name != com.sortify.aurora.engine.TrashStore.DIR }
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
        return File(canonical).listFiles { f -> f.name != com.sortify.aurora.engine.TrashStore.DIR }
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

    private fun createFileImpl(path: String): Boolean {
        val p = resolve(path) ?: return false
        if (needsPrivileged(p)) return privileged.createFileWithShizuku(p)
        if (!hasDirectAccess()) return false
        return runCatching { File(p).createNewFile() }.getOrDefault(false)
    }

    private fun writeImpl(path: String, bytes: ByteArray, cacheDir: File): Boolean = runCatching {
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

    private fun mkdirsImpl(path: String): Boolean {
        val p = resolve(path) ?: return false
        if (needsPrivileged(p)) return (if (useRoot()) privileged.makeDirWithRoot(p) else privileged.makeDirWithShizuku(p))
        if (!hasDirectAccess()) return false
        val dir = File(p)
        return dir.isDirectory || dir.mkdirs()
    }

    private fun deleteImpl(path: String): Boolean {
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

    private fun copyDirImpl(path: String, targetDir: String): Boolean {
        val source = resolve(path) ?: return false
        val destParent = resolve(targetDir) ?: return false
        val target = "$destParent/${source.substringAfterLast('/')}"
        if (needsPrivileged(source) || needsPrivileged(target)) return copy(source, target)
        if (!hasDirectAccess()) return false
        return FolderTransfer.copy(File(source), File(target)) == TransferResult.DONE
    }

    private fun deleteTreeImpl(path: String): List<String> {
        val p = resolve(path) ?: return listOf(path)
        if (FolderDelete.isProtected(p)) return listOf(p)
        if (needsPrivileged(p)) return if (useRoot()) privileged.deleteTreeWithRoot(p) else privileged.deleteTreeWithShizuku(p)
        if (!hasDirectAccess()) return listOf(p)
        return FolderDelete.deleteReporting(File(p))
    }

    private fun transferImpl(
        src: String,
        dst: String,
        move: Boolean,
        isCancelled: () -> Boolean,
        onProgress: (Long) -> Unit
    ): TransferResult {
        val s = resolve(src) ?: return TransferResult.SOURCE_MISSING
        val d = resolve(dst) ?: return TransferResult.FAILED
        if (needsPrivileged(s) || needsPrivileged(d)) {
            val ok = if (move) move(s, d) else copy(s, d)
            return if (ok) TransferResult.DONE else TransferResult.FAILED
        }
        if (!hasDirectAccess()) return TransferResult.FAILED
        val from = File(s)
        val to = File(d)
        val parent = to.parentFile ?: return TransferResult.FAILED
        if (!parent.canWrite()) return TransferResult.NOT_WRITABLE
        if (!(move && from.parentFile == parent)) {
            val needed = runCatching { from.walkTopDown().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)
            if (parent.usableSpace < needed) return TransferResult.NO_SPACE
        }
        return when {
            from.isDirectory && move -> FolderTransfer.move(from, to, isCancelled, onProgress)
            from.isDirectory -> FolderTransfer.copy(from, to, isCancelled, onProgress)
            move -> FileTransfer.move(from, to, isCancelled, onProgress)
            else -> FileTransfer.copy(from, to, isCancelled, onProgress)
        }
    }

    private fun deleteEmptyDirImpl(path: String): Boolean {
        val p = resolve(path) ?: return false
        if (StoragePaths.isRestricted(p)) return privileged.deleteEmptyDirWithShizuku(p)
        if (!hasDirectAccess()) return false
        val dir = File(p)
        return dir.isDirectory && dir.list()?.isEmpty() == true && dir.delete()
    }

    private fun copyImpl(src: String, dst: String): Boolean {
        val s = resolve(src) ?: return false
        val d = resolve(dst) ?: return false
        if (needsPrivileged(s) || needsPrivileged(d)) return (if (useRoot()) privileged.copyWithRoot(s, d) else privileged.copyWithShizuku(s, d))
        if (!hasDirectAccess()) return false
        return FileTransfer.copy(File(s), File(d)) == TransferResult.DONE
    }

    private fun moveImpl(src: String, dst: String): Boolean {
        val s = resolve(src) ?: return false
        val d = resolve(dst) ?: return false
        if (needsPrivileged(s) || needsPrivileged(d)) return (if (useRoot()) privileged.moveWithRoot(s, d) else privileged.moveWithShizuku(s, d))
        if (File(s).isDirectory) return FolderTransfer.move(File(s), File(d)) == TransferResult.DONE
        return FileTransfer.move(File(s), File(d)) == TransferResult.DONE
    }

    fun createFile(path: String): Boolean {
        val ok = createFileImpl(path)
        AppLog.result("create $path", ok)
        return ok
    }

    fun write(path: String, bytes: ByteArray, cacheDir: File): Boolean {
        val ok = writeImpl(path, bytes, cacheDir)
        AppLog.result("write $path", ok)
        return ok
    }

    fun mkdirs(path: String): Boolean {
        val ok = mkdirsImpl(path)
        AppLog.result("mkdir $path", ok)
        return ok
    }

    fun delete(path: String): Boolean {
        val ok = deleteImpl(path)
        AppLog.result("delete $path", ok)
        return ok
    }

    fun deleteEmptyDir(path: String): Boolean {
        val ok = deleteEmptyDirImpl(path)
        AppLog.result("delete folder $path", ok)
        return ok
    }

    fun copyDir(path: String, targetDir: String): Boolean {
        val ok = copyDirImpl(path, targetDir)
        AppLog.result("copy folder $path -> $targetDir", ok)
        return ok
    }

    fun copy(src: String, dst: String): Boolean {
        val ok = copyImpl(src, dst)
        AppLog.result("copy $src -> $dst", ok)
        return ok
    }

    fun move(src: String, dst: String): Boolean {
        val ok = moveImpl(src, dst)
        if (ok) onMoved(src, dst)
        AppLog.result("move $src -> $dst", ok)
        return ok
    }

    fun deleteTree(path: String): List<String> {
        val failed = deleteTreeImpl(path)
        AppLog.result("delete tree $path", failed.isEmpty())
        failed.take(50).forEach { AppLog.error("not deleted: $it") }
        return failed
    }

    fun transfer(
        src: String,
        dst: String,
        move: Boolean,
        isCancelled: () -> Boolean,
        onProgress: (Long) -> Unit
    ): TransferResult {
        val result = transferImpl(src, dst, move, isCancelled, onProgress)
        if (move && result == TransferResult.DONE) onMoved(src, dst)
        val line = "${if (move) "move" else "copy"} $src -> $dst: $result"
        if (result == TransferResult.DONE) AppLog.info(line) else AppLog.error(line)
        return result
    }

    var onMoved: (String, String) -> Unit = { _, _ -> }

    fun replaceFromFile(path: String, source: File): Boolean {
        val p = resolve(path) ?: return false
        val ok = runCatching {
            when {
                !needsPrivileged(p) -> hasDirectAccess() && SafeFiles.overwrite(source, File(p))
                useRoot() -> privileged.replaceWithRoot(p, source.path)
                else -> ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY)
                    .use { privileged.replaceWithShizuku(p, it) }
            }
        }.getOrDefault(false)
        AppLog.result("replace $path", ok)
        return ok
    }
}
