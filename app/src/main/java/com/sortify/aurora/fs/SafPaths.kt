package com.sortify.aurora.fs

import java.net.URLDecoder

object SafPaths {
    private const val AUTHORITY = "com.android.externalstorage.documents"
    private const val TREE_MARKER = "/tree/"
    private val sdVolume = Regex("[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}")

    fun toPath(treeUri: String): String? {
        if (!treeUri.contains("://$AUTHORITY/")) return null
        val index = treeUri.indexOf(TREE_MARKER)
        if (index < 0) return null
        val raw = treeUri.substring(index + TREE_MARKER.length).substringBefore('/')
        val documentId = URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8")
        val colon = documentId.indexOf(':')
        if (colon <= 0) return null
        val volume = documentId.substring(0, colon)
        val rel = documentId.substring(colon + 1).trim('/')
        if (rel.split('/').any { it == ".." }) return null
        val base = when {
            volume == "primary" -> "/storage/emulated/0"
            sdVolume.matches(volume) -> "/storage/$volume"
            else -> return null
        }
        return if (rel.isEmpty()) base else "$base/$rel"
    }
}
