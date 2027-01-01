package com.sortify.aurora.privileged

import android.os.ParcelFileDescriptor
import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.sortify.aurora.BuildConfig
import rikka.shizuku.Shizuku

object ShizukuBridge {
    private const val REQUEST_CODE = 4201
    private const val BINDER_WAIT_MS = 1500L

    @Volatile
    private var service: IShizukuFileService? = null

    @Volatile
    private var listenerAdded = false

    private const val SERVICE_WAIT_MS = 8_000L

    private const val TAG_SHIZUKU = "ShizukuBridge"

    @Volatile
    private var lastError: String? = null

    fun lastError(): String? = lastError

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = runCatching {
                if (binder != null && binder.pingBinder()) IShizukuFileService.Stub.asInterface(binder) else null
            }.getOrNull()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
        }
    }

    private inline fun guard(where: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Throwable) {
            lastError = "$where: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun ensureListener() {
        if (listenerAdded) return
        listenerAdded = true
        guard("pendengar") {
            Shizuku.addBinderReceivedListenerSticky { guard("binder received") { bind() } }
            Shizuku.addBinderDeadListener { service = null }
            Shizuku.addRequestPermissionResultListener { requestCode, grantResult ->
                if (requestCode == REQUEST_CODE && grantResult == PackageManager.PERMISSION_GRANTED) {
                    guard("izin") { bind() }
                }
            }
        }
    }

    fun state(): ShizukuState {
        ensureListener()
        return runCatching {
            if (!awaitBinder(BINDER_WAIT_MS)) return@runCatching ShizukuState.NOT_RUNNING
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                return@runCatching ShizukuState.NO_PERMISSION
            }
            bind()
            ShizukuState.READY
        }.getOrElse { e ->
            lastError = "status: ${e.message ?: e.javaClass.simpleName}"
            ShizukuState.NOT_RUNNING
        }
    }

    private fun awaitBinder(timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            if (Shizuku.pingBinder()) return true
            if (System.currentTimeMillis() >= deadline) return false
            Thread.sleep(150)
        }
    }

    fun requestPermission() {
        ensureListener()
        guard("requesting permission") {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(REQUEST_CODE)
            }
        }
    }

    fun list(path: String): List<String>? {
        if (state() != ShizukuState.READY) return null
        val first = listOnce(path)
        if (first != null) return first
        android.util.Log.w(TAG_SHIZUKU, "first list failed, retrying: $path")
        Thread.sleep(1_500)
        return listOnce(path)
    }

    private fun listOnce(path: String): List<String>? {
        val remote = awaitService()
        if (remote == null) {
            android.util.Log.w(TAG_SHIZUKU, "list: service not connected ($path)")
            return null
        }
        return runCatching {
            remote.listDirectory(path)?.split('\n')?.filter { it.isNotEmpty() }?.also {
                android.util.Log.d(TAG_SHIZUKU, "list $path -> ${it.size} entries")
            }
        }.getOrElse { e ->
            lastError = "daftar: ${e.message ?: e.javaClass.simpleName}"
            android.util.Log.w(TAG_SHIZUKU, "list failed ($path): ${e.message}")
            null
        }
    }

    fun copy(src: String, dst: String): Boolean = call { it.copyFile(src, dst) >= 0L }

    fun move(src: String, dst: String): Boolean = call { it.moveFile(src, dst) }

    fun makeDir(path: String): Boolean = call { it.makeDirectory(path) }

    fun delete(path: String): Boolean = call { it.deleteFile(path) }

    fun openRead(path: String): ParcelFileDescriptor? {
        if (state() != ShizukuState.READY) return null
        val remote = awaitService() ?: return null
        return runCatching { remote.openRead(path) }.getOrNull()
    }

    fun replace(path: String, source: ParcelFileDescriptor): Boolean = call { it.replaceFile(path, source) }

    fun createFile(path: String): Boolean = call { it.createFile(path) }

    fun rename(path: String, newName: String): Boolean = call { it.renameEntry(path, newName) }

    fun deleteTree(path: String): List<String> {
        var failed = listOf(path)
        call { service ->
            failed = service.deleteTree(path).toList()
            true
        }
        return failed
    }

    fun deleteEmptyDir(path: String): Boolean = call { it.deleteEmptyDirectory(path) }

    private fun call(block: (IShizukuFileService) -> Boolean): Boolean {
        if (state() != ShizukuState.READY) return false
        val remote = awaitService() ?: return false
        return runCatching { block(remote) }.getOrElse { e ->
            lastError = "operation: ${e.message ?: e.javaClass.simpleName}"
            false
        }
    }

    private fun awaitService(timeoutMs: Long = SERVICE_WAIT_MS): IShizukuFileService? {
        bind()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (service == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(50)
        }
        return service
    }

    private fun bind() {
        if (service != null) return
        guard("bind") {
            val component = ComponentName(BuildConfig.APPLICATION_ID, ShizukuFileService::class.java.name)
            val args = Shizuku.UserServiceArgs(component)
                .daemon(false)
                .processNameSuffix("files")
                .debuggable(BuildConfig.DEBUG)
                .version(BuildConfig.VERSION_CODE)
            Shizuku.bindUserService(args, connection)
        }
    }
}
