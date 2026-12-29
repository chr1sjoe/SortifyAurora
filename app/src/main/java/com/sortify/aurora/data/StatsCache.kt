package com.sortify.aurora.data

import android.content.Context
import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.CategoryStat
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class LocationStats(
    val scannedAt: Long,
    val fileCount: Int,
    val folderCount: Int,
    val totalBytes: Long,
    val categories: List<CategoryStat>
)

class StatsCache(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun save(locationId: Long, stats: LocationStats) {
        val categories = JSONArray()
        stats.categories.forEach { stat ->
            categories.put(
                JSONObject()
                    .put("c", stat.category.name)
                    .put("n", stat.count)
                    .put("b", stat.bytes)
            )
        }
        val json = JSONObject()
            .put("t", stats.scannedAt)
            .put("f", stats.fileCount)
            .put("d", stats.folderCount)
            .put("b", stats.totalBytes)
            .put("k", categories)
        prefs.edit().putString(key(locationId), json.toString()).apply()
    }

    fun load(locationId: Long): LocationStats? {
        val raw = prefs.getString(key(locationId), null) ?: return null
        return try {
            val json = JSONObject(raw)
            val array = json.getJSONArray("k")
            val categories = ArrayList<CategoryStat>(array.length())
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val category = runCatching { Category.valueOf(item.getString("c")) }.getOrNull() ?: continue
                categories.add(CategoryStat(category, item.getInt("n"), item.getLong("b")))
            }
            LocationStats(
                scannedAt = json.getLong("t"),
                fileCount = json.getInt("f"),
                folderCount = json.getInt("d"),
                totalBytes = json.getLong("b"),
                categories = categories
            )
        } catch (e: JSONException) {
            null
        }
    }

    fun remove(locationId: Long) {
        prefs.edit().remove(key(locationId)).apply()
    }

    private fun key(locationId: Long): String = "loc_$locationId"

    private companion object {
        const val PREFS = "stats_cache"
    }
}
