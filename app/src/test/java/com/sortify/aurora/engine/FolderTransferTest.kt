package com.sortify.aurora.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FolderTransferTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun source() = temp.newFolder("src").apply {
        File(this, "sub").mkdirs()
        File(this, "kosong").mkdirs()
        File(this, "sub/a.txt").writeText("isi")
    }

    @Test
    fun moveKeepsStructure() {
        val from = source()
        val to = File(temp.newFolder("out"), "src")
        assertEquals(TransferResult.DONE, FolderTransfer.move(from, to))
        assertFalse(from.exists())
        assertEquals("isi", File(to, "sub/a.txt").readText())
        assertEquals(true, File(to, "kosong").isDirectory)
    }

    @Test
    fun rejectsExistingAndNestedTarget() {
        val from = source()
        assertEquals(TransferResult.TARGET_EXISTS, FolderTransfer.copy(from, temp.newFolder("ada")))
        assertEquals(TransferResult.FAILED, FolderTransfer.copy(from, File(from, "sub/x")))
    }

    @Test
    fun cancelKeepsSourceAndLeavesNothing() {
        val from = source()
        val out = temp.newFolder("out")
        assertEquals(TransferResult.CANCELLED, FolderTransfer.move(from, File(out, "src"), { true }))
        assertEquals("isi", File(from, "sub/a.txt").readText())
        assertEquals(0, out.list()!!.size)
    }

    @Test
    fun rootScriptMovesFolder() {
        val from = source()
        val to = File(temp.newFolder("out"), "src")
        val code = ProcessBuilder("sh", "-c", RootScripts.move(from.path, to.path)).start().waitFor()
        assertEquals(0, code)
        assertFalse(from.exists())
        assertEquals("isi", File(to, "sub/a.txt").readText())
    }
}
