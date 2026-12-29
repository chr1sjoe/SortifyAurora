package com.sortify.aurora.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanOptionsTest {

    @Test
    fun defaultScansEverything() {
        assertTrue(ScanOptions().allowsFolder("Download/foto"))
    }

    @Test
    fun rootOnlyAllowsNoSubfolder() {
        val options = ScanOptions(recursive = false)
        assertFalse(options.allowsFolder("Download"))
        assertFalse(options.allowsFolder("Download/foto"))
    }

    @Test
    fun excludedFolderAndItsChildrenAreSkipped() {
        val options = ScanOptions(excludedFolders = setOf("cache"))
        assertFalse(options.allowsFolder("cache"))
        assertFalse(options.allowsFolder("cache/x/y"))
    }

    @Test
    fun exclusionMatchesWholeSegmentsOnly() {
        val options = ScanOptions(excludedFolders = setOf("cache"))
        assertTrue(options.allowsFolder("cachex"))
        assertTrue(options.allowsFolder("Foto/cache"))
    }

    @Test
    fun parseTrimsSlashesAndDropsEmptyAndParentEntries() {
        val parsed = parseExcludedFolders("/cache/, tmp\n  ..,, a//b ")
        assertEquals(setOf("cache", "tmp", "a/b"), parsed)
    }
}
