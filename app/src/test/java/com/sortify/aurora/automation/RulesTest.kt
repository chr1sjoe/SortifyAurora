package com.sortify.aurora.automation

import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.FileKind
import com.sortify.aurora.domain.IdMethod
import com.sortify.aurora.domain.MappingConfig
import com.sortify.aurora.domain.OrganizePlanner
import com.sortify.aurora.domain.ScannedFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RulesTest {

    private fun file(name: String, size: Long = 2_000L, id: String = name) = ScannedFile(
        documentId = id,
        uri = "content://test/$id",
        name = name,
        mime = "",
        size = size,
        lastModified = 1L,
        relativeDir = "",
        kind = FileKind(Category.OTHERS),
        method = IdMethod.NONE
    )

    private fun rule(
        id: String,
        priority: Int = 10,
        exts: Set<String> = emptySet(),
        contains: String = "",
        minBytes: Long = 0L,
        destination: String = "Dest-$id",
        enabled: Boolean = true
    ) = Rule(
        id = id,
        name = id,
        enabled = enabled,
        priority = priority,
        conditions = RuleConditions(extensions = exts, nameContains = contains, minSizeBytes = minBytes),
        destination = destination
    )

    @Test
    fun extensionsInOneRuleAreOrConditions() {
        val r = rule("img", exts = setOf("jpg", "png"))
        assertEquals("img", RuleEngine.match(file("a.png"), listOf(r))?.id)
        assertEquals("img", RuleEngine.match(file("B.JPG"), listOf(r))?.id)
        assertNull(RuleEngine.match(file("c.pdf"), listOf(r)))
    }

    @Test
    fun conditionsInOneRuleAreAndedTogether() {
        val r = rule("inv", exts = setOf("pdf"), contains = "invoice")
        assertEquals("inv", RuleEngine.match(file("invoice-1.pdf"), listOf(r))?.id)
        assertNull(RuleEngine.match(file("report.pdf"), listOf(r)))
    }

    @Test
    fun lowerPriorityNumberWinsWhenBothMatch() {
        val low = rule("low", priority = 10, exts = setOf("pdf"))
        val high = rule("high", priority = 20, exts = setOf("pdf"))
        assertEquals("low", RuleEngine.match(file("a.pdf"), listOf(high, low))?.id)
    }

    @Test
    fun disabledRulesAreIgnored() {
        val r = rule("off", exts = setOf("pdf"), enabled = false)
        assertNull(RuleEngine.match(file("a.pdf"), listOf(r)))
    }

    @Test
    fun minimumSizeIsRespected() {
        val r = rule("big", exts = setOf("zip"), minBytes = 10_000L)
        assertNull(RuleEngine.match(file("a.zip", size = 500L), listOf(r)))
        assertEquals("big", RuleEngine.match(file("a.zip", size = 50_000L), listOf(r))?.id)
    }

    @Test
    fun destinationCannotEscapeTheRootFolder() {
        val r = rule("x", exts = setOf("pdf"), destination = "../Documents//Invoices/")
        assertEquals("Organized/Lainnya/Documents/Invoices", RuleEngine.destinationPath(r))
    }

    @Test
    fun overridesWinOverAutomaticCategory() {
        val pdf = file("a.pdf", id = "doc-1")
        val plan = OrganizePlanner.plan(
            listOf(pdf),
            MappingConfig(),
            emptyMap(),
            mapOf("doc-1" to "Organized/Invoices")
        )
        assertEquals("Organized/Invoices", plan.moves.single().destDir)
    }
}
