package com.sortify.aurora.convert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfTargetsTest {

    @Test
    fun pdfIsRecognizedAsPdfSource() {
        assertEquals(SourceKind.PDF, ConversionCatalog.sourceKind("laporan.PDF"))
    }

    @Test
    fun pdfOffersPageImagesAndZipWrap() {
        val targets = ConversionCatalog.targetsFor("laporan.pdf")
        assertTrue(targets.contains(TargetFormat.PDF_IMAGES))
        assertTrue(targets.contains(TargetFormat.ZIP))
        assertFalse(targets.contains(TargetFormat.PDF))
    }

    @Test
    fun pageImagesAreZippedAsZip() {
        assertEquals("zip", TargetFormat.PDF_IMAGES.ext)
        assertEquals("application/zip", TargetFormat.PDF_IMAGES.mime)
    }

    @Test
    fun pageLimitIsConfigured() {
        assertEquals(200, ConversionCatalog.MAX_PDF_PAGES)
    }

    @Test
    fun pdfOffersSplitTargetInsteadOfPdfCopy() {
        val targets = ConversionCatalog.targetsFor("laporan.pdf")
        assertTrue(targets.contains(TargetFormat.PDF_SPLIT))
        assertEquals("zip", TargetFormat.PDF_SPLIT.ext)
    }

    @Test
    fun mergeIsNotOfferedForSingleFile() {
        assertFalse(ConversionCatalog.targetsFor("laporan.pdf").contains(TargetFormat.MERGE))
        assertEquals("pdf", TargetFormat.MERGE.ext)
    }

    @Test
    fun convertOptionsDefaultToOriginalSizeWithoutCrop() {
        val options = ConvertOptions()
        assertEquals(null, options.maxSide)
        assertFalse(options.squareCrop)
    }
}
