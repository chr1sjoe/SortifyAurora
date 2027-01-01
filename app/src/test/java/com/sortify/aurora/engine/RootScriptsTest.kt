package com.sortify.aurora.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class RootScriptsTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun sh(script: String) = ProcessBuilder("sh", "-c", script).start().waitFor()

    @Test
    fun copyAndMoveNeverOverwrite() {
        val src = temp.newFile("a b's.txt").apply { writeText("baru") }
        val dst = temp.newFile("lama.txt").apply { writeText("lama") }
        assertNotEquals(0, sh(RootScripts.copy(src.path, dst.path)))
        assertNotEquals(0, sh(RootScripts.move(src.path, dst.path)))
        assertEquals("lama", dst.readText())
        assertEquals("baru", src.readText())
    }

    @Test
    fun moveAcrossFoldersLeavesNoPartFile() {
        val src = temp.newFile("a.txt").apply { writeText("isi") }
        val dir = temp.newFolder("out")
        assertEquals(0, sh(RootScripts.move(src.path, File(dir, "a.txt").path)))
        assertEquals("isi", File(dir, "a.txt").readText())
        assertEquals(listOf("a.txt"), dir.list()!!.toList())
        assertEquals(false, src.exists())
    }
}
