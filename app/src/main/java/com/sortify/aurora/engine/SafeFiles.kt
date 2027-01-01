package com.sortify.aurora.engine

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

object SafeFiles {
    fun sanitize(name: String?): String {
        val clean = name.orEmpty().substringAfterLast('/').substringAfterLast('\\').filter { !it.isISOControl() }.trim()
        return if (clean.isEmpty() || clean == "." || clean == "..") "berkas" else clean.takeLast(200)
    }

    fun fingerprint(input: InputStream): String = input.use {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = it.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
        digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    fun store(input: InputStream, dir: File, name: String): File? {
        var part: File? = null
        return runCatching {
            val temp = File.createTempFile(".sortify-", ".part", dir).also { part = it }
            input.use { source -> temp.outputStream().use { source.copyTo(it); it.fd.sync() } }
            val target = File(dir, UniqueName.of(sanitize(name), false, dir.list().orEmpty().toSet()))
            if (!target.exists() && temp.renameTo(target)) target else null
        }.getOrNull().also { part?.delete() }
    }

    fun overwrite(source: File, target: File): Boolean {
        var part: File? = null
        return runCatching {
            val temp = File.createTempFile(".sortify-", ".part", target.absoluteFile.parentFile).also { part = it }
            source.inputStream().use { input -> temp.outputStream().use { input.copyTo(it); it.fd.sync() } }
            temp.length() == source.length() && target.isFile && temp.renameTo(target)
        }.getOrDefault(false).also { part?.delete() }
    }

    fun replace(
        target: String,
        backup: String,
        move: (String, String) -> Boolean,
        transfer: () -> TransferResult,
        discard: (String) -> Unit
    ): TransferResult {
        if (!move(target, backup)) return TransferResult.FAILED
        val result = runCatching(transfer).getOrDefault(TransferResult.FAILED)
        if (result == TransferResult.DONE || result == TransferResult.SOURCE_KEPT) discard(backup) else move(backup, target)
        return result
    }
}
