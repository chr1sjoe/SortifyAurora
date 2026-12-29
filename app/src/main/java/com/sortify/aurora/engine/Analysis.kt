package com.sortify.aurora.engine

import android.content.Context
import android.net.Uri
import com.sortify.aurora.domain.FileSignatures
import com.sortify.aurora.domain.ScannedFile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.security.MessageDigest
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.R

data class DuplicateGroup(val sizeBytes: Long, val files: List<ScannedFile>) {
    val wastedBytes: Long get() = sizeBytes * (files.size - 1)
}

data class BrokenFile(val file: ScannedFile, val reason: String)

object FileHasher {
    private const val BUFFER_SIZE = 64 * 1024

    fun sha256(context: Context, uri: Uri): String? = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
    } catch (e: Exception) {
        null
    }
}

object DuplicateFinder {
    suspend fun find(
        context: Context,
        files: List<ScannedFile>,
        partialBytes: Int = DEFAULT_PARTIAL_BYTES,
        onProgress: (done: Int, total: Int) -> Unit
    ): List<DuplicateGroup> {
        val sameSize = files
            .filter { it.size > 0 }
            .groupBy { it.size }
            .filterValues { it.size > 1 }
            .values
            .flatten()

        val byHead = HashMap<String, MutableList<ScannedFile>>()
        sameSize.forEachIndexed { index, file ->
            currentCoroutineContext().ensureActive()
            headHash(context, Uri.parse(file.uri), partialBytes)?.let { hash ->
                byHead.getOrPut("${file.size}:$hash") { mutableListOf() }.add(file)
            }
            onProgress(index + 1, sameSize.size)
        }

        val fullCandidates = byHead.values.filter { it.size > 1 }.flatten()
        val total = sameSize.size + fullCandidates.size
        val byFull = HashMap<String, MutableList<ScannedFile>>()
        fullCandidates.forEachIndexed { index, file ->
            currentCoroutineContext().ensureActive()
            FileHasher.sha256(context, Uri.parse(file.uri))?.let { hash ->
                byFull.getOrPut("${file.size}:$hash") { mutableListOf() }.add(file)
            }
            onProgress(sameSize.size + index + 1, total)
        }
        return byFull.values
            .filter { it.size > 1 }
            .map { DuplicateGroup(it.first().size, it) }
            .sortedByDescending { it.wastedBytes }
    }

    const val DEFAULT_PARTIAL_BYTES = 64 * 1024

    private fun headHash(context: Context, uri: Uri, bytes: Int): String? = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(bytes)
            var total = 0
            while (total < bytes) {
                val read = stream.read(buffer, total, bytes - total)
                if (read < 0) break
                total += read
            }
            digest.update(buffer, 0, total)
            digest.digest().joinToString("") { "%02x".format(it) }
        }
    } catch (e: Exception) {
        null
    }
}

object BrokenFileChecker {
    suspend fun check(
        context: Context,
        files: List<ScannedFile>,
        onProgress: (done: Int, total: Int) -> Unit
    ): List<BrokenFile> {
        val broken = ArrayList<BrokenFile>()
        files.forEachIndexed { index, file ->
            currentCoroutineContext().ensureActive()
            reasonFor(context, file)?.let { broken.add(BrokenFile(file, it)) }
            onProgress(index + 1, files.size)
        }
        return broken
    }

    private fun reasonFor(context: Context, file: ScannedFile): String? {
        if (file.size == 0L) return AppStrings.get(R.string.eng_empty_file)
        if (!FileSignatures.hasSignature(file.name)) return null
        val head = readHead(context, Uri.parse(file.uri), 16) ?: return AppStrings.get(R.string.eng_unreadable)
        return if (FileSignatures.matches(file.name, head) == false) {
            AppStrings.get(R.string.eng_content_mismatch)
        } else {
            null
        }
    }

    private fun readHead(context: Context, uri: Uri, count: Int): ByteArray? = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArray(count)
            var total = 0
            while (total < count) {
                val read = stream.read(buffer, total, count - total)
                if (read < 0) break
                total += read
            }
            buffer.copyOf(total)
        }
    } catch (e: Exception) {
        null
    }
}
