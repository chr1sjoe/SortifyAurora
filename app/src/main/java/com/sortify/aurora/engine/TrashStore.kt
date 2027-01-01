package com.sortify.aurora.engine

import java.io.File
import java.util.UUID

data class TrashEntry(val folder: File, val item: File, val origin: String, val trashedAt: Long)

object TrashStore {
    const val DIR = ".SortifyTrash"
    private const val ORIGIN = "origin"
    private const val DATA = "data"

    fun trash(item: File, volumeRoot: File, now: Long = System.currentTimeMillis()): Boolean {
        val source = item.absoluteFile
        val root = volumeRoot.absoluteFile
        if (!source.exists() || !source.path.startsWith(root.path + "/")) return false
        val trash = File(root, DIR)
        if (source == trash || source.path.startsWith(trash.path + "/")) return false
        val folder = File(trash, "$now-${UUID.randomUUID()}")
        val data = File(folder, DATA)
        val moved = runCatching {
            data.mkdirs()
            File(trash, ".nomedia").createNewFile()
            File(folder, ORIGIN).writeText(source.path)
            source.renameTo(File(data, source.name))
        }.getOrDefault(false)
        AppLog.result("to trash ${source.path}", moved)
        if (!moved) {
            data.delete()
            File(folder, ORIGIN).delete()
            folder.delete()
        }
        return moved
    }

    fun list(volumeRoot: File): List<TrashEntry> = File(volumeRoot, DIR).listFiles().orEmpty()
        .mapNotNull { folder ->
            val item = File(folder, DATA).listFiles()?.singleOrNull() ?: return@mapNotNull null
            val origin = runCatching { File(folder, ORIGIN).readText() }.getOrNull() ?: return@mapNotNull null
            TrashEntry(folder, item, origin, folder.name.substringBefore('-').toLongOrNull() ?: 0L)
        }
        .sortedByDescending { it.trashedAt }

    fun restore(entry: TrashEntry): File? {
        val wanted = File(entry.origin)
        val parent = wanted.parentFile ?: return null
        if (!parent.isDirectory && !parent.mkdirs()) return null
        var target = wanted
        var index = 1
        val extension = if (entry.item.isFile && wanted.name.lastIndexOf('.') > 0) "." + wanted.extension else ""
        val stem = wanted.name.removeSuffix(extension)
        while (target.exists()) target = File(parent, "$stem (${index++})$extension")
        if (!entry.item.renameTo(target)) return null
        discard(entry.folder)
        AppLog.info("restored ${target.path}")
        return target
    }

    fun delete(entry: TrashEntry, onProgress: (Int) -> Unit = {}): Boolean {
        if (entry.folder.parentFile?.name != DIR) return false
        val nodes = File(entry.folder, DATA).walkBottomUp().toList() + File(entry.folder, ORIGIN) + entry.folder
        AppLog.info("delete permanently ${entry.origin}")
        var ok = true
        nodes.forEachIndexed { index, node ->
            if (!node.delete() && node.exists()) ok = false
            onProgress((index + 1) * 100 / nodes.size)
        }
        return ok
    }

    private fun discard(folder: File): Boolean = folder.deleteRecursively()
}
