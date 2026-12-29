package com.sortify.aurora.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPreviewTest {

    private fun file(name: String, dir: String = "") = ScannedFile(
        documentId = "id-$dir/$name",
        uri = "content://$dir/$name",
        name = name,
        mime = "",
        size = 10L,
        lastModified = 0L,
        relativeDir = dir,
        kind = FileKind(Category.DOCUMENTS, null),
        method = IdMethod.EXTENSION,
        canMove = true
    )

    @Test
    fun existingFoldersIncludeAncestors() {
        val existing = FolderPreview.existingFolders(listOf(file("a.txt", "Foto/2026")), emptyList())
        assertTrue("Foto" in existing)
        assertTrue("Foto/2026" in existing)
    }

    @Test
    fun emptyFoldersCountAsExisting() {
        assertTrue("Kosong" in FolderPreview.existingFolders(emptyList(), listOf("Kosong")))
    }

    @Test
    fun newFoldersStopAtFirstExistingAncestor() {
        val created = FolderPreview.newFolders(setOf("Organized/Images"), setOf("Organized"))
        assertEquals(setOf("Organized/Images"), created)
    }

    @Test
    fun nothingExistingMeansRootAndCategoryAreNew() {
        val created = FolderPreview.newFolders(setOf("Organized/Images"), emptySet())
        assertEquals(setOf("Organized", "Organized/Images"), created)
    }

    @Test
    fun newFolderCountFromPlan() {
        val plan = OrganizePlanner.plan(listOf(file("a.txt")), MappingConfig(), emptyMap())
        assertEquals(2, FolderPreview.newFolderCount(plan.moves, emptySet()))
        assertEquals(0, FolderPreview.newFolderCount(plan.moves, setOf("Organized", "Organized/Documents")))
    }

    @Test
    fun nodesMarkNewFoldersAndCountFiles() {
        val plan = OrganizePlanner.plan(listOf(file("a.txt"), file("b.txt")), MappingConfig(), emptyMap())
        val nodes = FolderPreview.nodes(plan.moves, setOf("Organized"))
        val docs = nodes.single { it.path == "Organized/Documents" }
        assertEquals(2, docs.files)
        assertTrue(docs.isNew)
        assertTrue(!nodes.single { it.path == "Organized" }.isNew)
    }
}
