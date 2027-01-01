package com.sortify.aurora.privileged

import android.os.ParcelFileDescriptor
import android.content.Context

interface PrivilegedAccess {
    val supportsRootCheck: Boolean

    val supportsShizuku: Boolean

    fun describeVariant(): String

    fun checkRoot(): Boolean

    fun shizukuState(): ShizukuState

    fun shizukuDiagnosis(context: Context): String

    fun requestShizukuPermission()

    fun openReadWithShizuku(path: String): ParcelFileDescriptor? = null
    fun replaceWithRoot(path: String, sourcePath: String): Boolean = false
    fun replaceWithShizuku(path: String, source: ParcelFileDescriptor): Boolean = false
    fun createFileWithShizuku(path: String): Boolean = false
    fun renameWithShizuku(path: String, newName: String): Boolean = false
    fun deleteEmptyDirWithShizuku(path: String): Boolean = false
    fun deleteTreeWithShizuku(path: String): List<String> = listOf(path)
    fun deleteTreeWithRoot(path: String): List<String> = listOf(path)

    fun listWithShizuku(path: String): List<String>?

    fun copyWithShizuku(src: String, dst: String): Boolean

    fun moveWithShizuku(src: String, dst: String): Boolean

    fun makeDirWithShizuku(path: String): Boolean

    fun deleteWithShizuku(path: String): Boolean

    fun rootReady(): Boolean = false

    fun listWithRoot(path: String): List<String>? = null

    fun copyWithRoot(src: String, dst: String): Boolean = false
    fun moveWithRoot(src: String, dst: String): Boolean = false
    fun makeDirWithRoot(path: String): Boolean = false
    fun deleteWithRoot(path: String): Boolean = false
}

enum class ShizukuState { UNSUPPORTED, NOT_RUNNING, NO_PERMISSION, READY }
