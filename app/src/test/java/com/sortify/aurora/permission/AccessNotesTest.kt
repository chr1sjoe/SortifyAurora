package com.sortify.aurora.permission

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AccessNotesTest {

    @Test
    fun androidDataAndObbAreExplained() {
        assertNotNull(AccessNotes.restrictionFor("Internal storage/Android/data/com.game"))
        assertNotNull(AccessNotes.restrictionFor("Internal storage/Android/obb"))
    }

    @Test
    fun ordinaryFoldersHaveNoRestriction() {
        assertNull(AccessNotes.restrictionFor("Internal storage/Download"))
        assertNull(AccessNotes.restrictionFor("Internal storage/Android"))
    }
}
