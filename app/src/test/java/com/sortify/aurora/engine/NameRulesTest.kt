package com.sortify.aurora.engine

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NameRulesTest {

    @Test
    fun rejectsEmptyAndDotNames() {
        assertNotNull(NameRules.validate(""))
        assertNotNull(NameRules.validate("   "))
        assertNotNull(NameRules.validate(".."))
        assertNotNull(NameRules.validate("."))
    }

    @Test
    fun rejectsPathSeparators() {
        assertNotNull(NameRules.validate("a/b"))
        assertNotNull(NameRules.validate("a\\b"))
    }

    @Test
    fun acceptsNormalNames() {
        assertNull(NameRules.validate("laporan 2026.pdf"))
        assertNull(NameRules.validate("  foto.jpg  "))
    }

    @Test
    fun rejectsOverlongNames() {
        assertNotNull(NameRules.validate("x".repeat(201)))
        assertNull(NameRules.validate("x".repeat(200)))
    }
}
