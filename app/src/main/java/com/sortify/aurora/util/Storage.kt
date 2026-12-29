package com.sortify.aurora.util

import android.content.Context
import android.os.StatFs
import com.sortify.aurora.R
import com.sortify.aurora.util.AppStrings

data class StorageInfo(val totalBytes: Long, val freeBytes: Long) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
    val usedFraction: Float get() = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f
}

fun readStorage(context: Context): StorageInfo? = try {
    val path = context.getExternalFilesDir(null)?.path ?: context.filesDir.path
    val stat = StatFs(path)
    StorageInfo(totalBytes = stat.totalBytes, freeBytes = stat.availableBytes)
} catch (e: IllegalArgumentException) {
    null
}

data class VolumeInfo(val label: String, val totalBytes: Long, val freeBytes: Long) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
}

fun readVolumes(context: Context): List<VolumeInfo> {
    val dirs = context.getExternalFilesDirs(null).filterNotNull()
    return dirs.mapIndexedNotNull { index, dir ->
        try {
            val stat = StatFs(dir.path)
            VolumeInfo(
                label = if (index == 0) AppStrings.get(R.string.storage_internal) else AppStrings.get(R.string.storage_external, index),
                totalBytes = stat.totalBytes,
                freeBytes = stat.availableBytes
            )
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
