package com.sortify.aurora.fs

object StorageRef {
    const val PATH_PREFIX = "path:"

    fun ofPath(absolutePath: String): String = PATH_PREFIX + absolutePath

    fun isPath(ref: String): Boolean = ref.startsWith(PATH_PREFIX)

    fun pathOf(ref: String): String? = if (isPath(ref)) ref.removePrefix(PATH_PREFIX) else null

    fun forLocation(stored: String): String? =
        if (isPath(stored)) stored else SafPaths.toPath(stored)?.let { ofPath(it) }

    fun rootPathOf(stored: String): String? = forLocation(stored)?.let { pathOf(it) }
}
