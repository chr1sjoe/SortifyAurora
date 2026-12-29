package com.sortify.aurora.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderBytesTest {

    private fun file(name: String, size: Long) = ScannedFile(
        documentId = "id-$name",
        uri = "content://$name",
        name = name,
        mime = "",
        size = size,
        lastModified = 0L,
        relativeDir = "",
        kind = FileKind(Category.DOCUMENTS, null),
        method = IdMethod.EXTENSION,
        canMove = true
    )

    @Test
    fun nodeSumsBytesOfItsFiles() {
        val moves = OrganizePlanner.plan(
            listOf(file("a.txt", 100L), file("b.txt", 250L)), MappingConfig(), emptyMap()
        ).moves
        val node = FolderPreview.nodes(moves, emptySet()).single { it.path == "Organized/Documents" }
        assertEquals(350L, node.bytes)
    }

    @Test
    fun unknownSizeCountsAsZero() {
        val moves = OrganizePlanner.plan(listOf(file("a.txt", -1L)), MappingConfig(), emptyMap()).moves
        val node = FolderPreview.nodes(moves, emptySet()).single { it.path == "Organized/Documents" }
        assertEquals(0L, node.bytes)
    }
}
