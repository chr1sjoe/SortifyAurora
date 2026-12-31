package com.sortify.aurora.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileTransferTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun source() = folder.newFile("a.txt").apply { writeText("isi") }

    @Test
    fun copyKeepsSource() {
        val from = source()
        val to = File(folder.root, "out/b.txt")
        assertEquals(TransferResult.DONE, FileTransfer.copy(from, to))
        assertEquals("isi", to.readText())
        assertEquals("isi", from.readText())
    }

    @Test
    fun existingTargetIsUntouched() {
        val to = folder.newFile("b.txt").apply { writeText("lama") }
        assertEquals(TransferResult.TARGET_EXISTS, FileTransfer.move(source(), to))
        assertEquals("lama", to.readText())
    }

    @Test
    fun cancelLeavesNoPartialFile() {
        val from = source()
        val to = File(folder.root, "out/b.txt")
        assertEquals(TransferResult.CANCELLED, FileTransfer.move(from, to, isCancelled = { true }))
        assertEquals("isi", from.readText())
        assertEquals(0, to.parentFile!!.list()!!.size)
    }

    @Test
    fun moveRemovesSource() {
        val from = source()
        val to = File(folder.root, "out/b.txt")
        assertEquals(TransferResult.DONE, FileTransfer.move(from, to))
        assertFalse(from.exists())
        assertEquals("isi", to.readText())
    }

    @Test
    fun missingSource() {
        assertEquals(TransferResult.SOURCE_MISSING, FileTransfer.copy(File(folder.root, "x"), File(folder.root, "y")))
    }
}
