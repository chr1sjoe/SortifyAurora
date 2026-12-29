package com.sortify.aurora.data

import android.content.Context
import com.sortify.aurora.convert.TargetFormat
import org.json.JSONArray
import org.json.JSONObject

data class WatchFolder(
    val id: String,
    val inputUri: String,
    val outputUri: String,
    val label: String,
    val target: TargetFormat,
    val quality: Int,
    val maxSide: Int?,
    val square: Boolean
)

object WatchFolderStore {
    private const val PREFS = "watch_folders"
    private const val KEY = "items"

    fun load(context: Context): List<WatchFolder> = loadJsonList(context, PREFS, KEY) { item ->
        val target = runCatching { TargetFormat.valueOf(item.getString("target")) }.getOrNull()
        target?.let {
            WatchFolder(
                id = item.getString("id"),
                inputUri = item.getString("input"),
                outputUri = item.getString("output"),
                label = item.getString("label"),
                target = it,
                quality = item.getInt("quality"),
                maxSide = if (item.isNull("maxSide")) null else item.getInt("maxSide"),
                square = item.getBoolean("square")
            )
        }
    }

    private fun saveAll(context: Context, watches: List<WatchFolder>) {
        val array = JSONArray()
        watches.forEach { watch ->
            array.put(
                JSONObject()
                    .put("id", watch.id)
                    .put("input", watch.inputUri)
                    .put("output", watch.outputUri)
                    .put("label", watch.label)
                    .put("target", watch.target.name)
                    .put("quality", watch.quality)
                    .put("maxSide", watch.maxSide ?: JSONObject.NULL)
                    .put("square", watch.square)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    fun add(context: Context, watch: WatchFolder) {
        saveAll(context, load(context).filter { it.id != watch.id } + watch)
    }

    fun remove(context: Context, id: String) {
        saveAll(context, load(context).filter { it.id != id })
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("done_$id").apply()
    }

    fun processed(context: Context, id: String): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet("done_$id", emptySet()).orEmpty().toSet()

    fun markProcessed(context: Context, id: String, uri: String) {
        val updated = processed(context, id) + uri
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet("done_$id", updated).apply()
    }
}
