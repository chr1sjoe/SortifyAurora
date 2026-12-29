package com.sortify.aurora.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PathUndoCleanupTest {

    private val organizeRoot = "/storage/emulated/0/Download/Organized"

    @Test
    fun emptyFoldersInsideRootAreRemovedUpToRoot() {
        val images = organizeRoot + "/Images"
        val ops = UndoCleanupFakeOps(mutableSetOf(images, organizeRoot))
        PathUndo.removeEmptyFolders(ops, listOf(images), organizeRoot)
        assertEquals(listOf(images, organizeRoot), ops.deleted)
    }

    @Test
    fun cleanupStopsAtFirstFolderThatIsNotEmpty() {
        val images = organizeRoot + "/Images"
        val ops = UndoCleanupFakeOps(mutableSetOf(images))
        PathUndo.removeEmptyFolders(ops, listOf(images), organizeRoot)
        assertEquals(listOf(images), ops.deleted)
        assertEquals(listOf(images, organizeRoot), ops.attempts)
    }

    @Test
    fun foldersOutsideRootAreNeverTouched() {
        val outside = "/storage/emulated/0/Pictures/Foto"
        val ops = UndoCleanupFakeOps(mutableSetOf(outside))
        PathUndo.removeEmptyFolders(ops, listOf(outside), organizeRoot)
        assertTrue(ops.attempts.isEmpty())
        assertTrue(ops.deleted.isEmpty())
    }

    @Test
    fun outsideFolderNamedLikeRootIsNotTouched() {
        val outside = "/storage/emulated/0/Pictures/Organized/Foto"
        val ops = UndoCleanupFakeOps(mutableSetOf(outside, "/storage/emulated/0/Pictures/Organized"))
        PathUndo.removeEmptyFolders(ops, listOf(outside), organizeRoot)
        assertTrue(ops.attempts.isEmpty())
        assertTrue(ops.deleted.isEmpty())
    }
}

private class UndoCleanupFakeOps(private val emptyDirs: MutableSet<String>) : PathFileOps {
    val attempts = mutableListOf<String>()
    val deleted = mutableListOf<String>()

    override fun stat(path: String) = null
    override fun mkdirs(path: String) = true
    override fun copy(src: String, dst: String) = true
    override fun delete(path: String) = true
    override fun listNames(dir: String): Set<String> = emptySet()

    override fun deleteEmptyDir(path: String): Boolean {
        attempts += path
        val removed = emptyDirs.remove(path)
        if (removed) deleted += path
        return removed
    }
}
