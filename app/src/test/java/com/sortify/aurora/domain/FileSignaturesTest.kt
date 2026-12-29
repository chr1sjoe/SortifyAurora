package com.sortify.aurora.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileSignaturesTest {

    private val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
    private val zip = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00)

    @Test
    fun pngWithPngHeaderMatches() {
        assertEquals(true, FileSignatures.matches("foto.png", png))
    }

    @Test
    fun pdfNamedFileWithPngHeaderDoesNotMatch() {
        assertEquals(false, FileSignatures.matches("laporan.pdf", png))
    }

    @Test
    fun docxUsesZipSignature() {
        assertEquals(true, FileSignatures.matches("surat.docx", zip))
    }

    @Test
    fun unknownExtensionCannotBeChecked() {
        assertNull(FileSignatures.matches("data.xyz", png))
    }

    @Test
    fun headerShorterThanSignatureDoesNotMatch() {
        assertEquals(false, FileSignatures.matches("foto.jpg", ByteArray(0)))
    }

    @Test
    fun hasSignatureReportsOnlyKnownExtensions() {
        assertTrue(FileSignatures.hasSignature("arsip.7z"))
        assertFalse(FileSignatures.hasSignature("catatan.txt"))
    }
}
