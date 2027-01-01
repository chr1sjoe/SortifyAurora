package com.sortify.aurora.privileged

import android.os.ParcelFileDescriptor
import android.content.Context
import com.sortify.aurora.R
import com.sortify.aurora.engine.RootScripts
import com.sortify.aurora.util.AppStrings
import java.util.concurrent.TimeUnit

private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

object RootPrivilegedAccess : PrivilegedAccess {
    override val supportsRootCheck: Boolean = true

    override val supportsShizuku: Boolean = true

    override fun describeVariant(): String = AppStrings.get(R.string.priv_full_variant)

    private val TRANSFER_TIMEOUT_MS = 10 * 60 * 1000L

    @Volatile
    private var rootCache = false

    override fun checkRoot(): Boolean {
        val output = runSu("id -u")
        rootCache = output?.trim() == "0"
        return rootCache
    }

    override fun rootReady(): Boolean = rootCache

    override fun listWithRoot(path: String): List<String>? {
        if (!safe(path)) return null
        val out = runSu("cd ${quote(path)} && ls -1pA") ?: return null
        return out.lines().filter { it.isNotBlank() }.map { line ->
            val isDir = line.endsWith('/')
            "${line.removeSuffix("/")}\t0\t${if (isDir) "d" else "f"}"
        }
    }

    override fun copyWithRoot(src: String, dst: String): Boolean =
        safe(src) && safe(dst) && runSu(RootScripts.copy(src, dst), TRANSFER_TIMEOUT_MS) != null

    override fun moveWithRoot(src: String, dst: String): Boolean =
        safe(src) && safe(dst) && !Regex(".*/Android(/data|/obb|/media)?").matches(src) && runSu(RootScripts.move(src, dst), TRANSFER_TIMEOUT_MS) != null

    override fun makeDirWithRoot(path: String): Boolean =
        safe(path) && runSu("mkdir -p ${quote(path)}") != null

    override fun deleteWithRoot(path: String): Boolean =
        safe(path) && runSu("rm -f ${quote(path)}") != null

    private fun safe(path: String): Boolean =
        path.startsWith("/storage/") && !path.contains('\n') && !path.contains("..")

    private fun quote(path: String): String = RootScripts.quote(path)

    override fun shizukuState(): ShizukuState = ShizukuBridge.state()

    override fun shizukuDiagnosis(context: Context): String {
        val providerOk = runCatching {
            context.packageManager.resolveContentProvider("${context.packageName}.shizuku", 0) != null
        }.getOrDefault(false)
        val shizukuInstalled = runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        }.isSuccess
        val lines = mutableListOf(
            AppStrings.get(if (providerOk) R.string.diag_provider_ok else R.string.diag_provider_missing),
            AppStrings.get(if (shizukuInstalled) R.string.diag_shizuku_app_ok else R.string.diag_shizuku_app_missing)
        )
        ShizukuBridge.lastError()?.let { lines += AppStrings.get(R.string.diag_last_error, it) }
        return lines.joinToString("\n")
    }

    override fun requestShizukuPermission() = ShizukuBridge.requestPermission()

    override fun openReadWithShizuku(path: String) = ShizukuBridge.openRead(path)
    override fun replaceWithRoot(path: String, sourcePath: String): Boolean =
        safe(path) && runSu(RootScripts.replace(sourcePath, path), TRANSFER_TIMEOUT_MS) != null

    override fun replaceWithShizuku(path: String, source: ParcelFileDescriptor) = ShizukuBridge.replace(path, source)
    override fun createFileWithShizuku(path: String) = ShizukuBridge.createFile(path)
    override fun renameWithShizuku(path: String, newName: String) = ShizukuBridge.rename(path, newName)
    override fun deleteTreeWithShizuku(path: String) = ShizukuBridge.deleteTree(path)

    override fun deleteTreeWithRoot(path: String): List<String> {
        if (!safe(path) || com.sortify.aurora.engine.FolderDelete.isProtected(path)) return listOf(path)
        val output = runSu(RootScripts.deleteTree(path), TRANSFER_TIMEOUT_MS) ?: return listOf(path)
        return output.lines().filter { it.isNotBlank() }
    }

    override fun deleteEmptyDirWithShizuku(path: String) = ShizukuBridge.deleteEmptyDir(path)

    override fun listWithShizuku(path: String): List<String>? = ShizukuBridge.list(path)

    override fun copyWithShizuku(src: String, dst: String): Boolean = ShizukuBridge.copy(src, dst)

    override fun moveWithShizuku(src: String, dst: String): Boolean = ShizukuBridge.move(src, dst)

    override fun makeDirWithShizuku(path: String): Boolean = ShizukuBridge.makeDir(path)

    override fun deleteWithShizuku(path: String): Boolean = ShizukuBridge.delete(path)

    private fun runSu(command: String, timeoutMs: Long = 15_000L): String? = runCatching {
        val process = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        var output = ""
        val reader = Thread { output = process.inputStream.bufferedReader().use { it.readText() } }
        reader.start()
        reader.join(timeoutMs)
        if (reader.isAlive) {
            process.destroy()
            return@runCatching null
        }
        if (!process.waitFor(2, TimeUnit.SECONDS)) {
            process.destroy()
            return@runCatching null
        }
        if (process.exitValue() == 0) output else {
            com.sortify.aurora.engine.AppLog.error("su exit ${process.exitValue()}: ${output.take(300)}")
            null
        }
    }.getOrNull()
}
