package com.sortify.aurora.convert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArchiveSafetyTest {

    @Test
    fun parentTraversalIsRejected() {
        assertNull(ArchiveTools.safeRelativePath("../rahasia.txt"))
        assertNull(ArchiveTools.safeRelativePath("a/../../rahasia.txt"))
        assertNull(ArchiveTools.safeRelativePath("..\\rahasia.txt"))
    }

    @Test
    fun absolutePathsAreRejected() {
        assertNull(ArchiveTools.safeRelativePath("/etc/passwd"))
    }

    @Test
    fun normalEntriesKeepTheirStructure() {
        assertEquals("a/b/c.txt", ArchiveTools.safeRelativePath("a/b/c.txt"))
        assertEquals("x.txt", ArchiveTools.safeRelativePath("./x.txt"))
        assertEquals("a/b.txt", ArchiveTools.safeRelativePath("a\\b.txt"))
    }

    @Test
    fun emptyEntriesAreRejected() {
        assertNull(ArchiveTools.safeRelativePath(""))
        assertNull(ArchiveTools.safeRelativePath("./"))
    }
}
