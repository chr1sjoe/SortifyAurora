package com.sortify.aurora.domain

enum class OrganizeAction { MOVE, COPY }

enum class RecordStatus { PENDING, COPIED, DONE, PARTIAL, FAILED, UNDONE }

enum class BatchState { RUNNING, COMPLETED, CANCELLED, FAILED, INTERRUPTED, UNDONE, UNDO_PARTIAL }

data class MappingConfig(
    val rootName: String = DEFAULT_ROOT,
    val categoryFolders: Map<Category, String> = Category.entries.associateWith { it.defaultFolder },
    val categoryOverrides: Map<String, Category> = emptyMap(),
    val includeSubfolders: Boolean = true,
    val externalDestinations: Map<Category, ExternalDestination> = emptyMap()
) {
    fun folderFor(category: Category): String =
        categoryFolders[category]?.asFolderPath(category.defaultFolder) ?: category.defaultFolder

    companion object {
        const val DEFAULT_ROOT = "Organized"
    }
}

data class ExternalDestination(val treeUri: String, val label: String)

fun String.asPathSegment(fallback: String): String =
    replace('/', '-').replace('\\', '-').trim().trim('.').trim().ifEmpty { fallback }

fun String.asFolderPath(fallback: String): String =
    split('/').map { it.asPathSegment("") }.filter { it.isNotEmpty() }.joinToString("/").ifEmpty { fallback }

fun isInsideOrganizeRoot(path: String, locationRoots: List<String>, rootName: String): Boolean {
    val name = rootName.trim('/')
    if (name.isEmpty()) return false
    return locationRoots.any { location ->
        val organize = "${location.trimEnd('/')}/$name"
        path == organize || path.startsWith("$organize/")
    }
}
