package com.sortify.aurora.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SafeFilesTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun move(a: String, b: String) = File(a).renameTo(File(b))

    @Test
    fun failedReplaceRestoresOldFile() {
        val target = temp.newFile("a").apply { writeText("lama") }
        SafeFiles.replace(target.path, target.path + ".old", ::move, { TransferResult.CANCELLED }, { File(it).delete() })
        assertEquals("lama", target.readText())
    }

    @Test
    fun importNeverOverwritesAndStaysInside() {
        temp.newFile("a.txt").writeText("lama")
        val saved = SafeFiles.store("baru".byteInputStream(), temp.root, "../../a.txt")!!
        assertEquals("a (1).txt", saved.name)
        assertEquals(temp.root, saved.parentFile)
    }

    @Test
    fun overwriteReplacesContent() {
        val target = temp.newFile("t").apply { writeText("lama") }
        val edited = temp.newFile("e").apply { writeText("baru") }
        assertTrue(SafeFiles.overwrite(edited, target))
        assertEquals("baru", target.readText())
    }
}
