package com.sortify.aurora.engine

import android.content.Context
import org.json.JSONArray

object FileMarks {
    const val FAVORITES = "favorites"
    const val RECENT = "recent"
    private const val RECENT_LIMIT = 50

    fun list(context: Context, key: String): List<String> = runCatching {
        val array = JSONArray(prefs(context).getString(key, "[]"))
        List(array.length()) { array.getString(it) }
    }.getOrDefault(emptyList())

    fun save(context: Context, key: String, paths: List<String>) {
        prefs(context).edit().putString(key, JSONArray(paths).toString()).apply()
    }

    fun opened(context: Context, path: String) =
        save(context, RECENT, pushFront(list(context, RECENT), path, RECENT_LIMIT))

    fun renamed(context: Context, from: String, to: String) {
        listOf(FAVORITES, RECENT).forEach { save(context, it, repath(list(context, it), from, to)) }
    }

    fun pushFront(paths: List<String>, path: String, limit: Int): List<String> =
        (listOf(path) + (paths - path)).take(limit)

    fun repath(paths: List<String>, from: String, to: String): List<String> = paths
        .map { if (it == from || it.startsWith("$from/")) to + it.removePrefix(from) else it }
        .distinct()

    private fun prefs(context: Context) = context.getSharedPreferences("file_marks", Context.MODE_PRIVATE)
}
