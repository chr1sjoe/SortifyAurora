package com.sortify.aurora.ui.preview

import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewKindTest {

    @Test
    fun recognizesCommonImageExtensionsCaseInsensitively() {
        assertEquals(PreviewKind.IMAGE, previewKindOf("foto.jpg"))
        assertEquals(PreviewKind.IMAGE, previewKindOf("FOTO.PNG"))
        assertEquals(PreviewKind.IMAGE, previewKindOf("sketsa.WebP"))
    }

    @Test
    fun mapsDocumentsTextMediaAndArchives() {
        assertEquals(PreviewKind.PDF, previewKindOf("laporan.pdf"))
        assertEquals(PreviewKind.TEXT, previewKindOf("catatan.md"))
        assertEquals(PreviewKind.TEXT, previewKindOf("Main.kt"))
        assertEquals(PreviewKind.VIDEO, previewKindOf("klip.mkv"))
        assertEquals(PreviewKind.AUDIO, previewKindOf("lagu.flac"))
        assertEquals(PreviewKind.ARCHIVE, previewKindOf("aplikasi.apk"))
        assertEquals(PreviewKind.ARCHIVE, previewKindOf("backup.tar.gz"))
    }

    @Test
    fun unknownOrMissingExtensionsAreUnsupported() {
        assertEquals(PreviewKind.UNSUPPORTED, previewKindOf("dokumen.docx"))
        assertEquals(PreviewKind.UNSUPPORTED, previewKindOf("tanpaekstensi"))
        assertEquals(PreviewKind.UNSUPPORTED, previewKindOf("titik."))
        assertEquals(PreviewKind.UNSUPPORTED, previewKindOf(".tersembunyi"))
    }
}
