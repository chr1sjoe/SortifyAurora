package com.sortify.aurora.automation

import android.content.Context
import com.sortify.aurora.SortifyApp
import com.sortify.aurora.data.WatchedLocationEntity
import com.sortify.aurora.fs.PathAccess
import com.sortify.aurora.fs.StorageRef
import java.io.File

object DefaultLocations {
    private const val PREFS = "sortify_defaults"
    private const val KEY_SEEDED = "seeded"
    private const val ROOT = "/storage/emulated/0"
    private val folders = listOf("Download", "Documents", "DCIM", "Pictures", "Music", "Movies")

    suspend fun seedIfNeeded(app: SortifyApp) {
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SEEDED, false)) return
        if (!PathAccess.hasDirectAccess()) return
        val dao = app.database.locationDao()
        for (name in folders) {
            val path = "$ROOT/$name"
            if (!File(path).isDirectory) continue
            val ref = StorageRef.ofPath(path)
            if (dao.getByUri(ref) == null) {
                dao.insert(
                    WatchedLocationEntity(
                        treeUri = ref,
                        displayPath = path,
                        addedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }
}
