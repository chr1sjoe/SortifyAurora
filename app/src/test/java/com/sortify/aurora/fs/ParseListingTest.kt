package com.sortify.aurora.fs

import org.junit.Assert.assertEquals
import org.junit.Test

class ParseListingTest {

    @Test
    fun parsesFilesAndFoldersAndDropsBadLines() {
        val lines = listOf("com.app\t0\td", "a.txt\t12\tf", "bad line", "..\t0\td")
        val entries = parseListing("/storage/emulated/0/Android/data", lines)
        assertEquals(2, entries.size)
        assertEquals("/storage/emulated/0/Android/data/com.app", entries[0].path)
        assertEquals(true, entries[0].isDirectory)
        assertEquals(12L, entries[1].size)
        assertEquals(false, entries[1].isDirectory)
    }
}
