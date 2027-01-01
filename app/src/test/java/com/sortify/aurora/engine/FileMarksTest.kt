package com.sortify.aurora.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class FileMarksTest {
    @Test
    fun repathUpdatesChildrenOnly() {
        assertEquals(
            listOf("/x/new", "/x/new/f", "/x/older"),
            FileMarks.repath(listOf("/x/old", "/x/old/f", "/x/older"), "/x/old", "/x/new")
        )
    }
}
