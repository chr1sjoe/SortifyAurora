package com.sortify.aurora.data

import android.content.Context
import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.ExternalDestination
import com.sortify.aurora.fs.StorageRef

object ExternalDestinationStore {
    private const val PREFS = "external_destinations"

    fun load(context: Context): Map<Category, ExternalDestination> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Category.entries.mapNotNull { category ->
            val uri = prefs.getString("uri_${category.name}", null) ?: return@mapNotNull null
            val label = prefs.getString("label_${category.name}", null).orEmpty()
            category to ExternalDestination(StorageRef.forLocation(uri) ?: uri, label)
        }.toMap()
    }

    fun save(context: Context, destinations: Map<Category, ExternalDestination>) {
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        editor.clear()
        destinations.forEach { (category, destination) ->
            editor.putString("uri_${category.name}", destination.treeUri)
            editor.putString("label_${category.name}", destination.label)
        }
        editor.apply()
    }
}
