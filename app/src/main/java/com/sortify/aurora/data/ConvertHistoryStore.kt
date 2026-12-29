package com.sortify.aurora.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class ConvertRecord(
    val sourceName: String,
    val target: String,
    val outputName: String,
    val ok: Boolean,
    val message: String,
    val at: Long
)

class ConvertHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("convert_history", Context.MODE_PRIVATE)

    fun all(): List<ConvertRecord> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { decode(array.getJSONObject(it)) }
        } catch (e: JSONException) {
            emptyList()
        }
    }

    fun add(record: ConvertRecord) {
        val next = (listOf(record) + all()).take(MAX_RECORDS)
        val array = JSONArray()
        next.forEach { array.put(encode(it)) }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private fun encode(r: ConvertRecord): JSONObject = JSONObject()
        .put("s", r.sourceName)
        .put("t", r.target)
        .put("o", r.outputName)
        .put("k", r.ok)
        .put("m", r.message)
        .put("at", r.at)

    private fun decode(o: JSONObject): ConvertRecord = ConvertRecord(
        sourceName = o.getString("s"),
        target = o.getString("t"),
        outputName = o.getString("o"),
        ok = o.getBoolean("k"),
        message = o.getString("m"),
        at = o.getLong("at")
    )

    private companion object {
        const val KEY = "items"
        const val MAX_RECORDS = 50
    }
}
