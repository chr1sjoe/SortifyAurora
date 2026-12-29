package com.sortify.aurora.domain

enum class Category(val defaultFolder: String) {
    DOCUMENTS("Documents"),
    IMAGES("Images"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    ARCHIVES("Archives"),
    APPLICATIONS("Applications"),
    PROGRAMMING("Programming"),
    OTHERS("Others")
}

data class FileKind(val category: Category, val subfolder: String? = null)

enum class IdMethod { EXTENSION, MIME, MAGIC, NONE }

data class Identification(val kind: FileKind, val method: IdMethod)

data class ScannedFile(
    val documentId: String,
    val uri: String,
    val name: String,
    val mime: String,
    val size: Long,
    val lastModified: Long,
    val relativeDir: String,
    val kind: FileKind,
    val method: IdMethod,
    val canMove: Boolean = true
) {
    val category: Category get() = kind.category
    val relativePath: String get() = if (relativeDir.isEmpty()) name else "$relativeDir/$name"
}

data class ScanResult(
    val files: List<ScannedFile>,
    val folderCount: Int,
    val unreadableFolders: Int,
    val scannedAt: Long,
    val emptyFolders: List<String> = emptyList()
) {
    val totalBytes: Long = files.sumOf { maxOf(it.size, 0L) }
}

data class CategoryStat(val category: Category, val count: Int, val bytes: Long)

fun List<ScannedFile>.categoryStats(): List<CategoryStat> {
    val grouped = groupBy { it.category }
    return Category.entries.map { category ->
        val items = grouped[category].orEmpty()
        CategoryStat(category, items.size, items.sumOf { maxOf(it.size, 0L) })
    }
}

data class PlannedMove(
    val source: ScannedFile,
    val destDir: String,
    val destName: String,
    val destTree: String? = null,
    val destLabel: String? = null
) {
    val renamed: Boolean get() = destName != source.name
}

data class OrganizePlan(
    val rootName: String,
    val moves: List<PlannedMove>,
    val alreadyOrganized: Int,
    val excluded: Int
)
