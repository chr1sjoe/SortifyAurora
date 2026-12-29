package com.sortify.aurora.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class OrganizePlannerTest {

    private fun file(
        name: String,
        relDir: String = "",
        id: String = name,
        kind: FileKind = FileKind(Category.DOCUMENTS, "PDF")
    ) = ScannedFile(
        documentId = id,
        uri = "content://test/$id",
        name = name,
        mime = "application/pdf",
        size = 10L,
        lastModified = 1L,
        relativeDir = relDir,
        kind = kind,
        method = IdMethod.EXTENSION
    )

    @Test
    fun uniqueName_addsSuffixWhenNameIsTakenIgnoringCase() {
        assertEquals("A (1).pdf", OrganizePlanner.uniqueName("A.pdf", setOf("a.pdf")))
    }

    @Test
    fun uniqueName_skipsSuffixesAlreadyTaken() {
        assertEquals("a (2).pdf", OrganizePlanner.uniqueName("a.pdf", setOf("a.pdf", "a (1).pdf")))
    }

    @Test
    fun plan_sendsPdfToDocumentsPdfFolder() {
        val plan = OrganizePlanner.plan(listOf(file("report.pdf")), MappingConfig(), emptyMap())
        assertEquals(1, plan.moves.size)
        assertEquals("Organized/Documents/PDF", plan.moves.single().destDir)
        assertEquals("report.pdf", plan.moves.single().destName)
    }

    @Test
    fun plan_includesSubfoldersByDefault() {
        val plan = OrganizePlanner.plan(listOf(file("a.pdf", relDir = "Projects")), MappingConfig(), emptyMap())
        assertEquals(1, plan.moves.size)
    }

    @Test
    fun plan_skipsSubfoldersWhenDisabled() {
        val config = MappingConfig(includeSubfolders = false)
        val plan = OrganizePlanner.plan(listOf(file("a.pdf", relDir = "Projects")), config, emptyMap())
        assertEquals(0, plan.moves.size)
        assertEquals(1, plan.excluded)
    }

    @Test
    fun plan_marksFilesAlreadyInDestinationAsOrganized() {
        val config = MappingConfig(includeSubfolders = true)
        val plan = OrganizePlanner.plan(
            listOf(file("a.pdf", relDir = "Organized/Documents/PDF")),
            config,
            emptyMap()
        )
        assertEquals(0, plan.moves.size)
        assertEquals(1, plan.alreadyOrganized)
    }

    @Test
    fun plan_renamesCollisionsWithinSameRun() {
        val files = listOf(file("a.pdf", id = "1"), file("a.pdf", id = "2"))
        val plan = OrganizePlanner.plan(files, MappingConfig(), emptyMap())
        assertEquals(listOf("a.pdf", "a (1).pdf"), plan.moves.map { it.destName })
    }

    @Test
    fun plan_respectsNamesAlreadyPresentInDestination() {
        val existing = mapOf("Organized/Documents/PDF" to setOf("a.pdf"))
        val plan = OrganizePlanner.plan(listOf(file("a.pdf")), MappingConfig(), existing)
        assertEquals("a (1).pdf", plan.moves.single().destName)
    }

    @Test
    fun plan_honoursPerFileCategoryOverride() {
        val config = MappingConfig(categoryOverrides = mapOf("1" to Category.ARCHIVES))
        val plan = OrganizePlanner.plan(listOf(file("a.pdf", id = "1")), config, emptyMap())
        assertEquals("Organized/Archives", plan.moves.single().destDir)
    }
}
