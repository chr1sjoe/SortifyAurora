package com.sortify.aurora.engine

import com.sortify.aurora.fs.FsEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class PathScannerTest {
    private val root = "/storage/emulated/0/Download"

    private val fake: Map<String, List<FsEntry>?> = mapOf(
        root to listOf(
            FsEntry("$root/a.pdf", "a.pdf", 10L, false),
            FsEntry("$root/Proyek", "Proyek", 0L, true),
            FsEntry("$root/.tersembunyi", ".tersembunyi", 0L, true),
            FsEntry("$root/Rusak", "Rusak", 0L, true)
        ),
        "$root/Proyek" to listOf(
            FsEntry("$root/Proyek/b.txt", "b.txt", 5L, false),
            FsEntry("$root/Proyek/kosong", "kosong", 0L, true)
        ),
        "$root/Proyek/kosong" to emptyList(),
        "$root/Rusak" to null
    )

    private fun scan(options: ScanOptions = ScanOptions()) = runBlocking {
        PathScanner(list = { fake[it] }, readHead = { null }).scan(root, options = options) {}
    }

    @Test
    fun recursiveScanCollectsNestedFilesAndSkipsHiddenFolders() {
        val result = scan()
        assertEquals(listOf("a.pdf", "b.txt"), result.files.map { it.name })
        assertEquals(listOf("", "Proyek"), result.files.map { it.relativeDir })
        assertEquals(3, result.folderCount)
        assertEquals(listOf("Proyek/kosong"), result.emptyFolders)
    }

    @Test
    fun unreadableFolderIsCounted() {
        assertEquals(1, scan().unreadableFolders)
    }

    @Test
    fun excludedFolderIsSkippedWithItsFiles() {
        val result = scan(ScanOptions(excludedFolders = setOf("Proyek")))
        assertEquals(listOf("a.pdf"), result.files.map { it.name })
        assertEquals(1, result.folderCount)
    }

    @Test
    fun nonRecursiveScanOnlyReadsRoot() {
        val result = scan(ScanOptions(recursive = false))
        assertEquals(listOf("a.pdf"), result.files.map { it.name })
        assertEquals(0, result.folderCount)
    }

    @Test
    fun fileReferencesUsePathPrefix() {
        val first = scan().files.first()
        assertEquals("path:$root/a.pdf", first.documentId)
        assertEquals(first.documentId, first.uri)
    }
}
