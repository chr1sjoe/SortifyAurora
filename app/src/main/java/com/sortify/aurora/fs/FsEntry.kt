package com.sortify.aurora.fs

data class FsEntry(
    val path: String,
    val name: String,
    val size: Long,
    val isDirectory: Boolean,
    val lastModified: Long = 0L
)

fun parseListing(parent: String, lines: List<String>): List<FsEntry> =
    lines.mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size != 3) return@mapNotNull null
        val name = parts[0]
        if (name.isEmpty() || name == "." || name == "..") return@mapNotNull null
        FsEntry(
            path = "$parent/$name",
            name = name,
            size = parts[1].toLongOrNull() ?: 0L,
            isDirectory = parts[2] == "d"
        )
    }
