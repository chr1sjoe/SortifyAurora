package com.sortify.aurora.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FileIdentifierPhase7Test {

    private fun categoryOf(name: String): Category =
        FileIdentifier.identify(name, null) { null }.kind.category

    @Test
    fun newExtensionsAreRecognisedByExtension() {
        assertEquals(Category.DOCUMENTS, categoryOf("laporan.odt"))
        assertEquals(Category.IMAGES, categoryOf("scan.tiff"))
        assertEquals(Category.IMAGES, categoryOf("foto.avif"))
        assertEquals(Category.AUDIO, categoryOf("podcast.opus"))
        assertEquals(Category.ARCHIVES, categoryOf("arsip.bz2"))
        assertEquals(Category.ARCHIVES, categoryOf("arsip.xz"))
        assertEquals(Category.APPLICATIONS, categoryOf("aplikasi.apkm"))
    }
}
