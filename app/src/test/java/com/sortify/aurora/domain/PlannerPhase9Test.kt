package com.sortify.aurora.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlannerPhase9Test {
    private fun file(
        name: String,
        id: String = name,
        relDir: String = "",
        category: Category = Category.DOCUMENTS
    ) = ScannedFile(
        documentId = id,
        uri = "content://t/$id",
        name = name,
        mime = "",
        size = 1_000L,
        lastModified = 1L,
        relativeDir = relDir,
        kind = FileKind(category),
        method = IdMethod.NONE
    )

    @Test
    fun excludedFilesAreNotPlanned() {
        val plan = OrganizePlanner.plan(
            listOf(file("a.pdf", id = "a"), file("b.pdf", id = "b")),
            MappingConfig(),
            emptyMap(),
            excluded = setOf("a")
        )
        assertEquals(1, plan.moves.size)
        assertEquals("b.pdf", plan.moves.single().source.name)
        assertEquals(1, plan.excluded)
    }

    @Test
    fun renameChangesDestinationName() {
        val plan = OrganizePlanner.plan(
            listOf(file("scan001.pdf", id = "a")),
            MappingConfig(),
            emptyMap(),
            renames = mapOf("a" to "laporan.pdf")
        )
        assertEquals("laporan.pdf", plan.moves.single().destName)
        assertTrue(plan.moves.single().renamed)
    }

    @Test
    fun renameInsideDestinationFolderStillMovesTheFile() {
        val dest = OrganizePlanner.destinationDir(file("a.pdf"), MappingConfig())
        val plan = OrganizePlanner.plan(
            listOf(file("a.pdf", id = "a", relDir = dest)),
            MappingConfig(includeSubfolders = true),
            emptyMap(),
            renames = mapOf("a" to "b.pdf")
        )
        assertEquals(1, plan.moves.size)
        assertEquals("b.pdf", plan.moves.single().destName)
    }

    @Test
    fun renameToOwnNameIsNotAMove() {
        val dest = OrganizePlanner.destinationDir(file("a.pdf"), MappingConfig())
        val plan = OrganizePlanner.plan(
            listOf(file("a.pdf", id = "a", relDir = dest)),
            MappingConfig(includeSubfolders = true),
            emptyMap(),
            renames = mapOf("a" to "a.pdf")
        )
        assertEquals(0, plan.moves.size)
        assertEquals(1, plan.alreadyOrganized)
    }

    @Test
    fun nestedRootNameIsAllowed() {
        val config = MappingConfig(rootName = "Hasil/Akhir")
        val plan = OrganizePlanner.plan(listOf(file("a.pdf")), config, emptyMap())
        assertEquals("Hasil/Akhir/${Category.DOCUMENTS.defaultFolder}", plan.moves.single().destDir)
    }

    @Test
    fun nestedFolderNameIsSanitizedPerSegment() {
        val config = MappingConfig(
            categoryFolders = mapOf(Category.DOCUMENTS to "Surat/../Kontrak")
        )
        val plan = OrganizePlanner.plan(listOf(file("a.pdf")), config, emptyMap())
        assertEquals("Organized/Surat/Kontrak", plan.moves.single().destDir)
    }

    @Test
    fun nameConflictsWithinOnePlanGetSuffixes() {
        val plan = OrganizePlanner.plan(
            listOf(file("a.pdf", id = "1"), file("a.pdf", id = "2")),
            MappingConfig(),
            emptyMap()
        )
        assertEquals(listOf("a.pdf", "a (1).pdf"), plan.moves.map { it.destName })
    }
}
