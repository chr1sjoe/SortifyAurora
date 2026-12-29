package com.sortify.aurora.engine

import com.sortify.aurora.fs.FsEntry
import com.sortify.aurora.fs.PathAccess

object PathAccessOps : PathFileOps {
    override fun stat(path: String): FsEntry? {
        val parent = path.substringBeforeLast('/', "")
        val name = path.substringAfterLast('/')
        if (parent.isEmpty() || name.isEmpty()) return null
        return PathAccess.list(parent)?.firstOrNull { it.name == name }
    }

    override fun mkdirs(path: String): Boolean = PathAccess.mkdirs(path)

    override fun copy(src: String, dst: String): Boolean = PathAccess.copy(src, dst)

    override fun delete(path: String): Boolean = PathAccess.delete(path)

    override fun deleteEmptyDir(path: String): Boolean = PathAccess.deleteEmptyDir(path)

    override fun listNames(dir: String): Set<String> =
        PathAccess.list(dir)?.map { it.name.lowercase() }?.toSet() ?: emptySet()
}
