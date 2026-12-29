package com.sortify.aurora.util

import android.content.Context

class PerformanceStore(context: Context) {
    private val prefs = context.getSharedPreferences("performance", Context.MODE_PRIVATE)

    fun lowResource(): Boolean = prefs.getBoolean(K_LOW, false)

    fun setLowResource(on: Boolean) {
        prefs.edit().putBoolean(K_LOW, on).apply()
    }

    fun notifyIntervalMs(): Long = if (lowResource()) 2_000L else 800L

    fun partialHashBytes(): Int = if (lowResource()) 16 * 1024 else 64 * 1024

    fun minAutomationHours(): Int = if (lowResource()) 6 else 1

    private companion object {
        const val K_LOW = "low_resource"
    }
}
