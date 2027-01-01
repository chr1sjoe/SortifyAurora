package com.sortify.aurora.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class UniqueNameTest {
    @Test
    fun keepsExtensionAndSkipsTaken() {
        assertEquals("a (2).txt", UniqueName.of("a.txt", false, setOf("a.txt", "a (1).txt")))
        assertEquals("v1.0 (1)", UniqueName.of("v1.0", true, setOf("v1.0")))
        assertEquals("baru", UniqueName.of("baru", false, emptySet()))
    }
}
