package com.sortify.aurora.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files

class FolderDeleteTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun deletesTreeWithoutFollowingLinks() {
        val outside = temp.newFolder("luar").apply { File(this, "aman.txt").writeText("x") }
        val dir = temp.newFolder("hapus")
        File(dir, "a/b").mkdirs()
        File(dir, "a/b/f.txt").writeText("x")
        Files.createSymbolicLink(File(dir, "a/tautan").toPath(), outside.toPath())
        assertTrue(FolderDelete.delete(dir))
        assertFalse(dir.exists())
        assertTrue(File(outside, "aman.txt").exists())
    }

    @Test
    fun protectsStorageRoots() {
        listOf("/storage/emulated/0", "/storage/ABCD-1234", "/storage/emulated/0/Android", "/storage/emulated/0/Android/data/")
            .forEach { assertEquals(it, true, FolderDelete.isProtected(it)) }
        assertFalse(FolderDelete.isProtected("/storage/emulated/0/Android/data/com.app"))
    }
}
