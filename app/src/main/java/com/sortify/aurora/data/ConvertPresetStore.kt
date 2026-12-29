package com.sortify.aurora.data

import android.content.Context
import com.sortify.aurora.convert.TargetFormat
import org.json.JSONArray
import org.json.JSONObject

data class UserPreset(
    val name: String,
    val target: TargetFormat,
    val quality: Int,
    val maxSide: Int?,
    val square: Boolean
)

object ConvertPresetStore {
    private const val PREFS = "convert_presets"
    private const val KEY = "items"

    fun load(context: Context): List<UserPreset> = loadJsonList(context, PREFS, KEY) { item ->
        val target = runCatching { TargetFormat.valueOf(item.getString("target")) }.getOrNull()
        target?.let {
            UserPreset(
                name = item.getString("name"),
                target = it,
                quality = item.getInt("quality"),
                maxSide = if (item.isNull("maxSide")) null else item.getInt("maxSide"),
                square = item.getBoolean("square")
            )
        }
    }

    fun save(context: Context, presets: List<UserPreset>) {
        val array = JSONArray()
        presets.forEach { preset ->
            array.put(
                JSONObject()
                    .put("name", preset.name)
                    .put("target", preset.target.name)
                    .put("quality", preset.quality)
                    .put("maxSide", preset.maxSide ?: JSONObject.NULL)
                    .put("square", preset.square)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }
}
