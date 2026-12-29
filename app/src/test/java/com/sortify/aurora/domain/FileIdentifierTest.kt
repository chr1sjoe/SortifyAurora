package com.sortify.aurora.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FileIdentifierTest {

    @Test
    fun extensionWinsOverMimeAndIsCaseInsensitive() {
        val id = FileIdentifier.identify("Photo.JPG", "application/pdf") { null }
        assertEquals(Category.IMAGES, id.kind.category)
        assertEquals("JPG", id.kind.subfolder)
        assertEquals(IdMethod.EXTENSION, id.method)
    }

    @Test
    fun mimeIsUsedWhenExtensionIsMissing() {
        val id = FileIdentifier.identify("download", "video/mp4") { null }
        assertEquals(Category.VIDEOS, id.kind.category)
        assertEquals(IdMethod.MIME, id.method)
    }

    @Test
    fun magicBytesAreUsedAsLastResort() {
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val id = FileIdentifier.identify("scan", "application/octet-stream") { pngHeader }
        assertEquals(Category.IMAGES, id.kind.category)
        assertEquals("PNG", id.kind.subfolder)
        assertEquals(IdMethod.MAGIC, id.method)
    }

    @Test
    fun unknownFileFallsBackToOthers() {
        val id = FileIdentifier.identify("data.xyz", null) { byteArrayOf(1, 2, 3) }
        assertEquals(Category.OTHERS, id.kind.category)
        assertEquals(IdMethod.NONE, id.method)
    }
}
