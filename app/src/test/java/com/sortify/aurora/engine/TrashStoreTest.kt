package com.sortify.aurora.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TrashStoreTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun folderRoundTripKeepsStructure() {
        val dir = temp.newFolder("d")
        File(dir, "sub").mkdirs()
        File(dir, "sub/a.txt").writeText("isi")
        assertTrue(TrashStore.trash(dir, temp.root))
        assertFalse(dir.exists())
        TrashStore.restore(TrashStore.list(temp.root).single())
        assertEquals("isi", File(dir, "sub/a.txt").readText())
        assertTrue(TrashStore.list(temp.root).isEmpty())
    }

    @Test
    fun restoreNeverOverwrites() {
        val file = temp.newFile("a.txt").apply { writeText("lama") }
        TrashStore.trash(file, temp.root)
        file.writeText("baru")
        val restored = TrashStore.restore(TrashStore.list(temp.root).single())!!
        assertEquals("a (1).txt", restored.name)
        assertEquals("baru", file.readText())
        assertEquals("lama", restored.readText())
    }

    @Test
    fun purgeReportsProgressAndRemovesEntry() {
        val dir = temp.newFolder("d")
        File(dir, "a").writeText("1")
        TrashStore.trash(dir, temp.root)
        val seen = mutableListOf<Int>()
        assertTrue(TrashStore.delete(TrashStore.list(temp.root).single()) { seen.add(it) })
        assertEquals(100, seen.last())
        assertTrue(TrashStore.list(temp.root).isEmpty())
    }

    @Test
    fun rejectsRootAndOutside() {
        assertFalse(TrashStore.trash(temp.root, temp.root))
        assertFalse(TrashStore.trash(temp.newFile("x"), temp.newFolder("vol")))
    }
}
