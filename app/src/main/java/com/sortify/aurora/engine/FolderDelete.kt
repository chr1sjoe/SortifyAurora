package com.sortify.aurora.engine

import java.io.File
import java.nio.file.Files

object FolderDelete {
    private val PROTECTED = Regex("/storage/(emulated/\\d+|[^/]+)(/Android(/data|/obb|/media)?)?/?")

    fun isProtected(path: String): Boolean = path == "/storage/emulated" || PROTECTED.matches(path)

    fun delete(root: File): Boolean = deleteReporting(root).isEmpty()

    fun deleteReporting(root: File): List<String> {
        if (Files.isSymbolicLink(root.toPath()) || !root.isDirectory || isProtected(root.path)) return listOf(root.path)
        val failed = mutableListOf<String>()
        runCatching { deleteNode(root, failed) }
        if (failed.isEmpty() && root.exists()) failed.add(root.path)
        return failed
    }

    private fun deleteNode(node: File, failed: MutableList<String>) {
        if (!Files.isSymbolicLink(node.toPath())) node.listFiles()?.forEach { deleteNode(it, failed) }
        if (!node.delete() && node.exists() && node.listFiles().isNullOrEmpty()) failed.add(node.path)
    }
}
