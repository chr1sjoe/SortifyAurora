package com.sortify.aurora.fs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoragePathsTest {

    @Test
    fun pathInsideVolumeIsAllowed() {
        assertTrue(StoragePaths.isAllowed("/storage/emulated/0/Download/a.txt"))
        assertTrue(StoragePaths.isAllowed("/storage/1234-ABCD/Musik/lagu.mp3"))
    }

    @Test
    fun volumeRootAndOutsideStorageAreNotAllowed() {
        assertFalse(StoragePaths.isAllowed("/storage/emulated/0"))
        assertFalse(StoragePaths.isAllowed("/storage/1234-ABCD"))
        assertFalse(StoragePaths.isAllowed("/storage/emulated"))
        assertFalse(StoragePaths.isAllowed("/storage"))
        assertFalse(StoragePaths.isAllowed("/data/data/com.app"))
    }

    @Test
    fun androidDataAndObbAreRestricted() {
        assertTrue(StoragePaths.isRestricted("/storage/emulated/0/Android/data/com.app/files"))
        assertTrue(StoragePaths.isRestricted("/storage/emulated/0/Android/obb"))
        assertTrue(StoragePaths.isRestricted("/storage/1234-ABCD/Android/data/x"))
    }

    @Test
    fun nestedAndroidFolderIsNotRestricted() {
        assertFalse(StoragePaths.isRestricted("/storage/emulated/0/Download/Android/data"))
        assertFalse(StoragePaths.isRestricted("/storage/emulated/0/Download/a.txt"))
    }

    @Test
    fun relativePathSkipsVolumeSegments() {
        assertEquals("Download/a.txt", StoragePaths.relativeToVolume("/storage/emulated/0/Download/a.txt"))
        assertEquals("", StoragePaths.relativeToVolume("/storage/emulated/0"))
        assertEquals(null, StoragePaths.relativeToVolume("/data/x"))
    }
}
