package com.sortify.aurora.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExternalDestinationTest {

    private fun file(name: String, dir: String = "", id: String = "id-$dir/$name") = ScannedFile(
        documentId = id,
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

    private val outside = ExternalDestination("content://tree/dokumen", "Dokumen luar")
    private val config = MappingConfig(externalDestinations = mapOf(Category.DOCUMENTS to outside))

    @Test
    fun categoryGoesToExternalTreeAtItsRoot() {
        val move = OrganizePlanner.plan(listOf(file("a.txt")), config, emptyMap()).moves.single()
        assertEquals("content://tree/dokumen", move.destTree)
        assertEquals("", move.destDir)
        assertEquals("Dokumen luar", move.destLabel)
        assertEquals("a.txt", move.destName)
    }

    @Test
    fun fileInsideLocationRootIsNotTreatedAsOrganized() {
        val plan = OrganizePlanner.plan(listOf(file("a.txt")), config, emptyMap())
        assertEquals(1, plan.moves.size)
        assertEquals(0, plan.alreadyOrganized)
    }

    @Test
    fun nameConflictInsideExternalFolderGetsSuffix() {
        val files = listOf(file("a.txt", id = "satu"), file("a.txt", id = "dua"))
        val moves = OrganizePlanner.plan(files, config, emptyMap()).moves
        assertEquals(listOf("a.txt", "a (1).txt"), moves.map { it.destName })
    }

    @Test
    fun existingNamesInExternalFolderAreRespected() {
        val existing = mapOf("ext:content://tree/dokumen" to setOf("a.txt"))
        val move = OrganizePlanner.plan(listOf(file("a.txt")), config, existing).moves.single()
        assertEquals("a (1).txt", move.destName)
    }

    @Test
    fun automationRuleOverridesExternalDestination() {
        val f = file("a.txt")
        val move = OrganizePlanner.plan(listOf(f), config, emptyMap(), overrides = mapOf(f.documentId to "Organized/Lain"))
            .moves.single()
        assertNull(move.destTree)
        assertEquals("Organized/Lain", move.destDir)
    }

    @Test
    fun previewShowsExternalFolderWithoutCountingItAsNew() {
        val moves = OrganizePlanner.plan(listOf(file("a.txt")), config, emptyMap()).moves
        val nodes = FolderPreview.nodes(moves, emptySet())
        val node = nodes.single { it.path == "Dokumen luar" }
        assertEquals(1, node.files)
        assertEquals(false, node.isNew)
        assertEquals(0, FolderPreview.newFolderCount(moves, emptySet()))
    }
}
