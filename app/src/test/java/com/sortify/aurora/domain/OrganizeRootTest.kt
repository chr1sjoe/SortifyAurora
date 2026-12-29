package com.sortify.aurora.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrganizeRootTest {

    private val download = "/storage/emulated/0/Download"

    @Test
    fun pathInsideOrganizeRootIsDetected() {
        assertTrue(isInsideOrganizeRoot("$download/Organized/Foto", listOf(download), "Organized"))
    }

    @Test
    fun organizeRootItselfIsDetected() {
        assertTrue(isInsideOrganizeRoot("$download/Organized", listOf(download), "Organized"))
    }

    @Test
    fun pathOutsideOrganizeRootIsAllowed() {
        assertFalse(isInsideOrganizeRoot("/storage/emulated/0/Pictures/Foto", listOf(download), "Organized"))
    }

    @Test
    fun folderNamedLikeRootOutsideLocationIsAllowed() {
        assertFalse(isInsideOrganizeRoot("/storage/emulated/0/Pictures/Organized/Foto", listOf(download), "Organized"))
    }

    @Test
    fun folderWhoseNameOnlyStartsWithRootIsAllowed() {
        assertFalse(isInsideOrganizeRoot("$download/OrganizedX", listOf(download), "Organized"))
    }

    @Test
    fun anyLocationCanContainTheRoot() {
        val locations = listOf("/storage/emulated/0/Pictures", download)
        assertTrue(isInsideOrganizeRoot("$download/Organized/x", locations, "Organized"))
    }

    @Test
    fun emptyRootNameBlocksNothing() {
        assertFalse(isInsideOrganizeRoot("$download/Foto", listOf(download), "/"))
    }
}
