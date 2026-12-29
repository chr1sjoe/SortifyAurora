package com.sortify.aurora.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal fun <T : Any> loadJsonList(context: Context, prefs: String, key: String, parse: (JSONObject) -> T?): List<T> {
    val raw = context.getSharedPreferences(prefs, Context.MODE_PRIVATE).getString(key, null)
        ?: return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { index -> parse(array.getJSONObject(index)) }
    }.getOrDefault(emptyList())
}
