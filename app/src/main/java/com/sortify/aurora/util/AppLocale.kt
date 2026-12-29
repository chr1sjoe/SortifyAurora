package com.sortify.aurora.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

enum class AppLanguage(val tag: String) { SYSTEM(""), ENGLISH("en"), INDONESIAN("in") }

object AppLocale {
    private const val PREFS = "locale"
    private const val KEY = "language"

    fun saved(context: Context): AppLanguage {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return AppLanguage.entries.firstOrNull { it.name == raw } ?: AppLanguage.SYSTEM
    }

    fun save(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, language.name).apply()
    }

    fun wrap(base: Context): Context {
        val language = saved(base)
        if (language == AppLanguage.SYSTEM) return base
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale(language.tag))
        return base.createConfigurationContext(config)
    }
}
