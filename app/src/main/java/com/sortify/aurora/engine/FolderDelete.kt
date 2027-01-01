package com.sortify.aurora.engine

import java.io.File
import java.nio.file.Files

object FolderDelete {
    private val PROTECTED = Regex("/storage/(emulated/\\d+|[^/]+)(/Android(/data|/obb|/media)?)?/?")

    fun isProtected(path: String): Boolean = path == "/storage/emulated" || PROTECTED.matches(path)

    fun delete(root: File): Boolean {
        if (Files.isSymbolicLink(root.toPath()) || !root.isDirectory || isProtected(root.path)) return false
        runCatching { deleteNode(root) }
        return !root.exists()
    }

    private fun deleteNode(node: File) {
        if (!Files.isSymbolicLink(node.toPath())) node.listFiles()?.forEach(::deleteNode)
        node.delete()
    }
}
