package com.sortify.aurora.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class FileMarksTest {
    @Test
    fun pushMovesToFrontWithoutDuplicateAndCaps() {
        assertEquals(listOf("b", "a"), FileMarks.pushFront(listOf("a", "b", "c"), "b", 2))
    }

    @Test
    fun repathUpdatesChildrenOnly() {
        assertEquals(
            listOf("/x/new", "/x/new/f", "/x/older"),
            FileMarks.repath(listOf("/x/old", "/x/old/f", "/x/older"), "/x/old", "/x/new")
        )
    }
}
