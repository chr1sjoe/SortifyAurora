package com.sortify.aurora.engine

import com.sortify.aurora.data.IndexEntry
import com.sortify.aurora.domain.FileIdentifier
import com.sortify.aurora.domain.FileKind
import com.sortify.aurora.domain.IdMethod
import com.sortify.aurora.domain.ScanResult
import com.sortify.aurora.domain.ScannedFile
import com.sortify.aurora.fs.FsEntry
import com.sortify.aurora.fs.StorageRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class PathScanner(
    private val list: (String) -> List<FsEntry>?,
    private val readHead: (String) -> ByteArray?
) {
    suspend fun scan(
        rootPath: String,
        previous: Map<String, IndexEntry> = emptyMap(),
        options: ScanOptions = ScanOptions(),
        onProgress: (ScanProgress) -> Unit
    ): ScanResult = withContext(Dispatchers.IO) {
        val files = ArrayList<ScannedFile>()
        val emptyFolders = ArrayList<String>()
        val pending = ArrayDeque<Pair<String, String>>()
        pending.addLast(rootPath to "")
        var subfolders = 0
        var unreadable = 0
        var visited = 0

        while (pending.isNotEmpty()) {
            ensureActive()
            if (visited >= MAX_DIRECTORIES) break
            val (dirPath, relDir) = pending.removeFirst()
            visited++
            val children = runCatching { list(dirPath) }.getOrNull()
            if (children == null) {
                unreadable++
                continue
            }
            if (children.isEmpty() && relDir.isNotEmpty()) emptyFolders.add(relDir)
            for (entry in children) {
                if (entry.name.startsWith('.')) continue
                if (entry.isDirectory) {
                    val path = join(relDir, entry.name)
                    if (depthOf(path) <= MAX_DEPTH && options.allowsFolder(path)) {
                        subfolders++
                        pending.addLast(entry.path to path)
                    }
                } else if (options.includesFiles(relDir)) {
                    files.add(toScanned(entry, relDir, previous))
                }
            }
            onProgress(ScanProgress(files.size, visited, relDir.ifEmpty { "/" }))
        }
        ScanResult(
            files = files,
            folderCount = subfolders,
            unreadableFolders = unreadable,
            scannedAt = System.currentTimeMillis(),
            emptyFolders = emptyFolders
        )
    }

    private fun toScanned(entry: FsEntry, relDir: String, previous: Map<String, IndexEntry>): ScannedFile {
        val ref = StorageRef.ofPath(entry.path)
        val old = previous[ref]
        val kind: FileKind
        val method: IdMethod
        if (old != null && old.name == entry.name && old.size == entry.size && old.lastModified == entry.lastModified) {
            kind = FileKind(old.category, old.subfolder)
            method = old.method
        } else {
            val identification = FileIdentifier.identify(entry.name, null) {
                runCatching { readHead(entry.path) }.getOrNull()
            }
            kind = identification.kind
            method = identification.method
        }
        return ScannedFile(
            documentId = ref,
            uri = ref,
            name = entry.name,
            mime = "",
            size = entry.size,
            lastModified = entry.lastModified,
            relativeDir = relDir,
            kind = kind,
            method = method,
            canMove = true
        )
    }

    private fun join(parent: String, name: String): String =
        if (parent.isEmpty()) name else "$parent/$name"

    private fun depthOf(relPath: String): Int = relPath.count { it == '/' } + 1

    private companion object {
        const val MAX_DIRECTORIES = 20_000
        const val MAX_DEPTH = 40
    }
}
