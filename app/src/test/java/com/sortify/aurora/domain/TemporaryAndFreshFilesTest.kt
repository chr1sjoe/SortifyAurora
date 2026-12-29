package com.sortify.aurora.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TemporaryAndFreshFilesTest {

    private val now = 1_000_000_000L

    private fun file(name: String, modified: Long) = ScannedFile(
        documentId = "id-$name",
        uri = "content://$name",
        name = name,
        mime = "",
        size = 10L,
        lastModified = modified,
        relativeDir = "",
        kind = FileKind(Category.DOCUMENTS, null),
        method = IdMethod.EXTENSION,
        canMove = true
    )

    @Test
    fun unfinishedDownloadIsNotPlanned() {
        val plan = OrganizePlanner.plan(listOf(file("laporan.pdf.crdownload", 0L)), MappingConfig(), emptyMap(), now = now)
        assertTrue(plan.moves.isEmpty())
    }

    @Test
    fun justModifiedFileIsPlannedForManualOrganize() {
        val plan = OrganizePlanner.plan(listOf(file("foto.jpg", now - 30_000L)), MappingConfig(), emptyMap(), now = now)
        assertEquals(1, plan.moves.size)
    }

    @Test
    fun oldStableFileIsPlanned() {
        val plan = OrganizePlanner.plan(listOf(file("foto.jpg", now - 10 * 60_000L)), MappingConfig(), emptyMap(), now = now)
        assertEquals(1, plan.moves.size)
    }
}
