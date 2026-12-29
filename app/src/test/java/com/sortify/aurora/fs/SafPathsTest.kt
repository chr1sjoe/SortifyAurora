package com.sortify.aurora.fs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SafPathsTest {

    private val tree = "content://com.android.externalstorage.documents/tree/"

    @Test
    fun primaryFolderBecomesEmulatedPath() {
        assertEquals("/storage/emulated/0/Download", SafPaths.toPath(tree + "primary%3ADownload"))
    }

    @Test
    fun primaryRootBecomesVolumeRoot() {
        assertEquals("/storage/emulated/0", SafPaths.toPath(tree + "primary%3A"))
    }

    @Test
    fun sdCardNestedFolderIsDecoded() {
        assertEquals("/storage/1234-ABCD/Music/Album", SafPaths.toPath(tree + "1234-ABCD%3AMusic%2FAlbum"))
    }

    @Test
    fun otherProvidersHaveNoLocalPath() {
        assertNull(SafPaths.toPath("content://com.google.android.apps.docs.storage/tree/xyz"))
    }

    @Test
    fun parentTraversalIsRejected() {
        assertNull(SafPaths.toPath(tree + "primary%3A..%2Fdata"))
    }

    @Test
    fun unknownVolumeIsRejected() {
        assertNull(SafPaths.toPath(tree + "weird%3AFoo"))
    }
}
