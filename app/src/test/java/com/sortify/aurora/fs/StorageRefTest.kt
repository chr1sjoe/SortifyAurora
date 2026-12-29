package com.sortify.aurora.fs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StorageRefTest {

    @Test
    fun pathRefRoundTrips() {
        val ref = StorageRef.ofPath("/storage/emulated/0/Download")
        assertEquals("path:/storage/emulated/0/Download", ref)
        assertEquals("/storage/emulated/0/Download", StorageRef.pathOf(ref))
        assertEquals(null, StorageRef.pathOf("content://x/tree/y"))
    }

    @Test
    fun pathLocationIsKeptAsIs() {
        assertEquals("path:/storage/emulated/0/Music", StorageRef.forLocation("path:/storage/emulated/0/Music"))
    }

    @Test
    fun legacyPrimaryTreeIsConvertedToPathRef() {
        val legacy = "content://com.android.externalstorage.documents/tree/primary%3ADownload"
        assertEquals("path:/storage/emulated/0/Download", StorageRef.forLocation(legacy))
    }

    @Test
    fun legacyOtherProviderCannotBeConverted() {
        assertNull(StorageRef.forLocation("content://com.google.android.apps.docs.storage/tree/xyz"))
    }

    @Test
    fun rootPathHasNoPrefix() {
        val legacy = "content://com.android.externalstorage.documents/tree/primary%3ADownload%2FAudio"
        assertEquals("/storage/emulated/0/Download/Audio", StorageRef.rootPathOf(legacy))
        assertEquals("/storage/emulated/0/Music", StorageRef.rootPathOf("path:/storage/emulated/0/Music"))
        assertNull(StorageRef.rootPathOf("content://com.google.android.apps.docs.storage/tree/xyz"))
    }
}
