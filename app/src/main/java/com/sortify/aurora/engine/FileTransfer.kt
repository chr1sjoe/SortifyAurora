package com.sortify.aurora.engine

import java.io.File
import java.io.IOException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files

enum class TransferResult { DONE, SOURCE_MISSING, TARGET_EXISTS, CANCELLED, FAILED, SOURCE_KEPT, NOT_WRITABLE, NO_SPACE }

object FileTransfer {
    fun copy(
        from: File,
        to: File,
        isCancelled: () -> Boolean = { false },
        onProgress: (Long) -> Unit = {}
    ): TransferResult {
        if (!from.isFile) return TransferResult.SOURCE_MISSING
        if (to.exists()) return TransferResult.TARGET_EXISTS
        val parent = to.absoluteFile.parentFile ?: return TransferResult.FAILED
        var part: File? = null
        return try {
            parent.mkdirs()
            val temp = File.createTempFile(".sortify-", ".part", parent).also { part = it }
            val expected = from.length()
            var written = 0L
            from.inputStream().use { input ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        if (isCancelled()) return TransferResult.CANCELLED
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        written += read
                        onProgress(written)
                    }
                    output.fd.sync()
                }
            }
            if (written != expected || temp.length() != expected) return TransferResult.FAILED
            temp.setLastModified(from.lastModified())
            Files.move(temp.toPath(), to.toPath())
            TransferResult.DONE
        } catch (e: FileAlreadyExistsException) {
            TransferResult.TARGET_EXISTS
        } catch (e: IOException) {
            TransferResult.FAILED
        } catch (e: SecurityException) {
            TransferResult.FAILED
        } finally {
            part?.delete()
        }
    }

    fun move(
        from: File,
        to: File,
        isCancelled: () -> Boolean = { false },
        onProgress: (Long) -> Unit = {}
    ): TransferResult {
        if (!from.isFile) return TransferResult.SOURCE_MISSING
        if (to.exists()) return TransferResult.TARGET_EXISTS
        if (from.absoluteFile.parentFile == to.absoluteFile.parentFile && from.renameTo(to)) return TransferResult.DONE
        val copied = copy(from, to, isCancelled, onProgress)
        if (copied != TransferResult.DONE) return copied
        return if (from.delete()) TransferResult.DONE else TransferResult.SOURCE_KEPT
    }
}
