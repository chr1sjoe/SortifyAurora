package com.sortify.aurora.convert

import android.content.Context
import java.io.File

object ConvertOutput {
    const val DEFAULT_DIR = "/storage/emulated/0/Download/Konversi"
    private const val PREFS = "convert_output"
    private const val KEY = "dir"

    fun load(context: Context): File {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return File(saved ?: DEFAULT_DIR)
    }

    fun save(context: Context, dir: File) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, dir.path).apply()
    }
}
