package com.sortify.aurora.engine

import java.io.File
import java.nio.file.Files

object FolderTransfer {
    fun copy(from: File, to: File): TransferResult {
        if (!from.isDirectory) return TransferResult.SOURCE_MISSING
        if (to.exists()) return TransferResult.TARGET_EXISTS
        if (to.canonicalPath.startsWith(from.canonicalPath + File.separator)) return TransferResult.FAILED
        val parent = to.absoluteFile.parentFile ?: return TransferResult.FAILED
        val part = File(parent, ".sortify-${System.nanoTime()}.part")
        return try {
            val nodes = nodes(from)
            if (nodes.any { Files.isSymbolicLink(it.toPath()) } || !part.mkdirs()) return TransferResult.FAILED
            for (node in nodes.drop(1)) {
                val target = File(part, node.relativeTo(from).path)
                val ok = if (node.isDirectory) target.mkdir() else FileTransfer.copy(node, target) == TransferResult.DONE
                if (!ok) return TransferResult.FAILED
            }
            if (!to.exists() && part.renameTo(to)) TransferResult.DONE else TransferResult.FAILED
        } catch (e: java.io.IOException) {
            TransferResult.FAILED
        } finally {
            if (part.exists()) part.deleteRecursively()
        }
    }

    fun move(from: File, to: File): TransferResult {
        if (!from.isDirectory) return TransferResult.SOURCE_MISSING
        if (to.exists()) return TransferResult.TARGET_EXISTS
        if (from.absoluteFile.parentFile == to.absoluteFile.parentFile && from.renameTo(to)) return TransferResult.DONE
        val copied = copy(from, to)
        if (copied != TransferResult.DONE) return copied
        runCatching { nodes(from) }.getOrNull()?.asReversed()?.forEach { node ->
            val twin = File(to, node.relativeTo(from).path)
            if (node.isDirectory || (twin.isFile && twin.length() == node.length())) node.delete()
        }
        return if (from.exists()) TransferResult.SOURCE_KEPT else TransferResult.DONE
    }

    private fun nodes(root: File): List<File> = root.walkTopDown()
        .onEnter { !Files.isSymbolicLink(it.toPath()) }
        .onFail { _, e -> throw e }
        .toList()
}
