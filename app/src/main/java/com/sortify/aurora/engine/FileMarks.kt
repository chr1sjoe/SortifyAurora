package com.sortify.aurora.engine

import android.content.Context
import org.json.JSONArray

object FileMarks {
    const val FAVORITES = "favorites"

    fun list(context: Context, key: String): List<String> = runCatching {
        val array = JSONArray(prefs(context).getString(key, "[]"))
        List(array.length()) { array.getString(it) }
    }.getOrDefault(emptyList())

    fun save(context: Context, key: String, paths: List<String>) {
        prefs(context).edit().putString(key, JSONArray(paths).toString()).apply()
    }

    fun renamed(context: Context, from: String, to: String) {
        save(context, FAVORITES, repath(list(context, FAVORITES), from, to))
    }

    fun repath(paths: List<String>, from: String, to: String): List<String> = paths
        .map { if (it == from || it.startsWith("$from/")) to + it.removePrefix(from) else it }
        .distinct()

    private fun prefs(context: Context) = context.getSharedPreferences("file_marks", Context.MODE_PRIVATE)
}
