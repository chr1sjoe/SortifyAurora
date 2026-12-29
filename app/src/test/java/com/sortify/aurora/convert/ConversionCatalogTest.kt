package com.sortify.aurora.convert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversionCatalogTest {

    @Test
    fun zipSourceCanOnlyBeExtracted() {
        assertEquals(listOf(TargetFormat.EXTRACT), ConversionCatalog.targetsFor("paket.zip"))
        assertEquals(SourceKind.ARCHIVE, ConversionCatalog.sourceKind("paket.ZIP"))
    }

    @Test
    fun rarAndSevenZipSourcesCanOnlyBeExtracted() {
        assertEquals(listOf(TargetFormat.EXTRACT), ConversionCatalog.targetsFor("paket.rar"))
        assertEquals(listOf(TargetFormat.EXTRACT), ConversionCatalog.targetsFor("data.7Z"))
        assertEquals(SourceKind.ARCHIVE, ConversionCatalog.sourceKind("data.7z"))
    }

    @Test
    fun imagesCanBeWrappedInZipAndKeepSameFormatOut() {
        val targets = ConversionCatalog.targetsFor("foto.png")
        assertTrue(TargetFormat.ZIP in targets)
        assertFalse(TargetFormat.PNG in targets)
    }

    @Test
    fun unsupportedFilesAreOfferedZipAndSevenZip() {
        assertEquals(
            listOf(TargetFormat.ZIP, TargetFormat.SEVEN_Z),
            ConversionCatalog.targetsFor("dokumen.docx")
        )
        assertEquals(SourceKind.UNSUPPORTED, ConversionCatalog.sourceKind("dokumen.docx"))
    }

    @Test
    fun wavStillConvertsToM4aAndCanBeArchived() {
        assertEquals(
            listOf(TargetFormat.M4A, TargetFormat.ZIP, TargetFormat.SEVEN_Z),
            ConversionCatalog.targetsFor("rekaman.wav")
        )
    }
}
