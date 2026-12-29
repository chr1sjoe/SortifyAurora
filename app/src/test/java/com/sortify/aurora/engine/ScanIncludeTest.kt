package com.sortify.aurora.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanIncludeTest {

    private val chosen = ScanOptions(includedFolders = setOf("Foto/2026"))

    @Test
    fun parentsOfChosenFolderAreVisitedButNotOtherBranches() {
        assertTrue(chosen.allowsFolder("Foto"))
        assertTrue(chosen.allowsFolder("Foto/2026"))
        assertTrue(chosen.allowsFolder("Foto/2026/Liburan"))
        assertFalse(chosen.allowsFolder("Musik"))
        assertFalse(chosen.allowsFolder("Foto/2025"))
    }

    @Test
    fun filesOnlyComeFromChosenFolders() {
        assertTrue(chosen.includesFiles("Foto/2026"))
        assertTrue(chosen.includesFiles("Foto/2026/Liburan"))
        assertFalse(chosen.includesFiles("Foto"))
        assertFalse(chosen.includesFiles(""))
    }

    @Test
    fun emptySelectionKeepsScanningEverything() {
        assertTrue(ScanOptions().includesFiles(""))
        assertTrue(ScanOptions().includesFiles("Musik"))
    }

    @Test
    fun rootOnlyKeepsOnlyRootFiles() {
        val rootOnly = ScanOptions(recursive = false)
        assertTrue(rootOnly.includesFiles(""))
        assertFalse(rootOnly.includesFiles("Foto"))
    }
}
