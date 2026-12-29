package com.sortify.aurora.engine

import android.content.Context

data class ScanOptions(
    val recursive: Boolean = true,
    val excludedFolders: Set<String> = emptySet(),
    val includedFolders: Set<String> = emptySet()
) {
    fun allowsFolder(relativePath: String): Boolean {
        if (!recursive) return false
        if (excludedFolders.any { excluded -> relativePath == excluded || relativePath.startsWith("$excluded/") }) {
            return false
        }
        if (includedFolders.isEmpty()) return true
        return includedFolders.any { included ->
            relativePath == included || relativePath.startsWith("$included/") || included.startsWith("$relativePath/")
        }
    }

    fun includesFiles(relDir: String): Boolean {
        if (!recursive) return relDir.isEmpty()
        if (excludedFolders.any { excluded -> relDir == excluded || relDir.startsWith("$excluded/") }) return false
        if (includedFolders.isEmpty()) return true
        return includedFolders.any { included -> relDir == included || relDir.startsWith("$included/") }
    }
}

fun parseExcludedFolders(raw: String): Set<String> =
    raw.split(',', '\n')
        .map { it.trim().trim('/').replace(Regex("/+"), "/") }
        .filter { it.isNotEmpty() && ".." !in it.split('/') }
        .toSet()

object ScanOptionsStore {
    private const val PREFS = "scan_options"

    fun load(context: Context, locationId: Long): ScanOptions {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return ScanOptions(
            recursive = prefs.getBoolean("recursive_$locationId", true),
            excludedFolders = prefs.getStringSet("excluded_$locationId", emptySet()).orEmpty().toSet(),
            includedFolders = prefs.getStringSet("included_$locationId", emptySet()).orEmpty().toSet()
        )
    }

    fun save(context: Context, locationId: Long, options: ScanOptions) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("recursive_$locationId", options.recursive)
            .putStringSet("excluded_$locationId", options.excludedFolders.toSet())
            .putStringSet("included_$locationId", options.includedFolders.toSet())
            .apply()
    }
}
