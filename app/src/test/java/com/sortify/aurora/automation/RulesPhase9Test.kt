package com.sortify.aurora.automation

import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.FileKind
import com.sortify.aurora.domain.IdMethod
import com.sortify.aurora.domain.ScannedFile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesPhase9Test {

    private val now = 1_700_000_000_000L
    private val day = 24L * 60L * 60L * 1000L

    private fun file(
        name: String,
        mime: String = "",
        category: Category = Category.OTHERS,
        ageDays: Long = 0L
    ) = ScannedFile(
        documentId = name,
        uri = "content://t/$name",
        name = name,
        mime = mime,
        size = 5_000L,
        lastModified = now - ageDays * day,
        relativeDir = "",
        kind = FileKind(category),
        method = IdMethod.NONE
    )

    @Test
    fun mimePrefixMatchesOnlyThatType() {
        val c = RuleConditions(mimePrefixes = setOf("image/"))
        assertTrue(RuleEngine.matches(file("a.jpg", mime = "image/jpeg"), c, now))
        assertFalse(RuleEngine.matches(file("a.pdf", mime = "application/pdf"), c, now))
    }

    @Test
    fun categoryFilterMatchesOnlySelectedCategories() {
        val c = RuleConditions(categories = setOf(Category.DOCUMENTS))
        assertTrue(RuleEngine.matches(file("a.txt", category = Category.DOCUMENTS), c, now))
        assertFalse(RuleEngine.matches(file("a.jpg", category = Category.IMAGES), c, now))
    }

    @Test
    fun olderThanDaysRequiresOldFiles() {
        val c = RuleConditions(olderThanDays = 30)
        assertTrue(RuleEngine.matches(file("lama", ageDays = 60L), c, now))
        assertFalse(RuleEngine.matches(file("baru", ageDays = 2L), c, now))
    }

    @Test
    fun newerThanDaysRequiresRecentFiles() {
        val c = RuleConditions(newerThanDays = 7)
        assertTrue(RuleEngine.matches(file("baru", ageDays = 2L), c, now))
        assertFalse(RuleEngine.matches(file("lama", ageDays = 20L), c, now))
    }

    @Test
    fun unknownModifiedTimeFailsAgeRules() {
        val f = file("tanpa-waktu").copy(lastModified = 0L)
        assertFalse(RuleEngine.matches(f, RuleConditions(olderThanDays = 1), now))
    }

    @Test
    fun conditionsAreAndedAcrossTypeAndAge() {
        val c = RuleConditions(mimePrefixes = setOf("image/"), olderThanDays = 30)
        assertTrue(RuleEngine.matches(file("foto.jpg", mime = "image/jpeg", ageDays = 60L), c, now))
        assertFalse(RuleEngine.matches(file("foto-baru.jpg", mime = "image/jpeg", ageDays = 2L), c, now))
        assertFalse(RuleEngine.matches(file("dokumen.pdf", mime = "application/pdf", ageDays = 60L), c, now))
    }
}
