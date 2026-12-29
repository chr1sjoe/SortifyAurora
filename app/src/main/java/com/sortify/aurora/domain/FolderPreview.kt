package com.sortify.aurora.domain

data class DestinationNode(val path: String, val files: Int, val isNew: Boolean, val bytes: Long = 0L)

object FolderPreview {
    fun existingFolders(files: List<ScannedFile>, emptyFolders: List<String>): Set<String> {
        val result = HashSet<String>()
        files.forEach { addWithAncestors(it.relativeDir, result) }
        emptyFolders.forEach { addWithAncestors(it, result) }
        return result
    }

    fun newFolders(destinations: Set<String>, existing: Set<String>): Set<String> {
        val result = HashSet<String>()
        for (destination in destinations) {
            var current = destination
            while (current.isNotEmpty() && current !in existing) {
                result.add(current)
                current = parentOf(current)
            }
        }
        return result
    }

    fun newFolderCount(moves: List<PlannedMove>, existing: Set<String>): Int =
        newFolders(moves.filter { it.destTree == null }.mapTo(HashSet()) { it.destDir }, existing).size

    fun nodes(moves: List<PlannedMove>, existing: Set<String>): List<DestinationNode> {
        val groups = moves.groupBy { it.destLabel ?: it.destDir }
        val internalDirs = moves.filter { it.destTree == null }.mapTo(HashSet()) { it.destDir }
        val created = newFolders(internalDirs, existing)
        val ancestors = internalDirs.flatMapTo(HashSet()) { ancestorsOf(it) }
        return (groups.keys + created + ancestors).sorted().map { path ->
            val list = groups[path].orEmpty()
            DestinationNode(
                path = path,
                files = list.size,
                isNew = path in created,
                bytes = list.sumOf { maxOf(it.source.size, 0L) }
            )
        }
    }

    private fun addWithAncestors(path: String, into: MutableSet<String>) {
        var current = path
        while (current.isNotEmpty() && into.add(current)) {
            current = parentOf(current)
        }
    }

    private fun ancestorsOf(path: String): List<String> {
        val result = ArrayList<String>()
        var current = parentOf(path)
        while (current.isNotEmpty()) {
            result.add(current)
            current = parentOf(current)
        }
        return result
    }

    private fun parentOf(path: String): String {
        val cut = path.lastIndexOf('/')
        return if (cut < 0) "" else path.substring(0, cut)
    }
}
