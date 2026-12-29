package com.sortify.aurora.fs

object StoragePaths {
    const val ROOT = "/storage/"

    private val twoSegmentVolumes = setOf("emulated", "self")

    fun relativeToVolume(canonicalPath: String): String? {
        if (!canonicalPath.startsWith(ROOT)) return null
        val parts = canonicalPath.removePrefix(ROOT).split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null
        val volumeSegments = if (parts[0] in twoSegmentVolumes) 2 else 1
        if (parts.size < volumeSegments) return null
        return parts.drop(volumeSegments).joinToString("/")
    }

    fun isAllowed(canonicalPath: String): Boolean = relativeToVolume(canonicalPath)?.isNotEmpty() == true

    fun isRestricted(canonicalPath: String): Boolean {
        val rel = relativeToVolume(canonicalPath) ?: return false
        return rel == "Android/data" || rel.startsWith("Android/data/") ||
            rel == "Android/obb" || rel.startsWith("Android/obb/")
    }
}
