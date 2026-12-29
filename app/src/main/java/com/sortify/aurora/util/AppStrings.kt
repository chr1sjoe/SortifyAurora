package com.sortify.aurora.util

import android.content.Context

object AppStrings {
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun get(id: Int, vararg args: Any?): String {
        val base = appContext ?: return ""
        val localized = AppLocale.wrap(base)
        return if (args.isEmpty()) localized.getString(id) else localized.getString(id, *args)
    }
}
