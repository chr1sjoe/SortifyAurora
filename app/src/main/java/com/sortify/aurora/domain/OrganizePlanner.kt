package com.sortify.aurora.domain

object OrganizePlanner {
    fun destinationDir(
        file: ScannedFile,
        config: MappingConfig,
        overrides: Map<String, String> = emptyMap()
    ): String {
        overrides[file.documentId]?.let { return it }
        val chosen = config.categoryOverrides[file.documentId] ?: file.category
        val keepSubfolder = chosen == file.category
        return listOfNotNull(
            config.rootName.asFolderPath(MappingConfig.DEFAULT_ROOT),
            config.folderFor(chosen),
            file.kind.subfolder?.takeIf { keepSubfolder }
        ).joinToString("/")
    }

    fun destinationDirs(
        files: List<ScannedFile>,
        config: MappingConfig,
        overrides: Map<String, String> = emptyMap()
    ): Set<String> =
        files.filter { isCandidate(it, config) }.mapTo(HashSet()) { destinationDir(it, config, overrides) }

    fun plan(
        files: List<ScannedFile>,
        config: MappingConfig,
        existingNames: Map<String, Set<String>>,
        overrides: Map<String, String> = emptyMap(),
        excluded: Set<String> = emptySet(),
        renames: Map<String, String> = emptyMap(),
        now: Long = System.currentTimeMillis()
    ): OrganizePlan {
        val taken = HashMap<String, MutableSet<String>>()
        existingNames.forEach { (dir, names) -> taken[dir] = names.mapTo(HashSet()) { it.lowercase() } }

        val moves = mutableListOf<PlannedMove>()
        var alreadyOrganized = 0
        var skipped = 0
        for (file in files) {
            if (!isCandidate(file, config, now) || file.documentId in excluded) {
                skipped++
                continue
            }
            val external = externalFor(file, config, overrides)
            val dest = if (external != null) "" else destinationDir(file, config, overrides)
            val baseName = renames[file.documentId]
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.asPathSegment(file.name)
                ?: file.name
            if (external == null && file.relativeDir == dest && baseName == file.name) {
                alreadyOrganized++
                continue
            }
            val names = taken.getOrPut(takenKey(dest, external)) { HashSet() }
            val finalName = uniqueName(baseName, names)
            names.add(finalName.lowercase())
            moves.add(PlannedMove(file, dest, finalName, external?.treeUri, external?.label))
        }
        return OrganizePlan(
            rootName = config.rootName.asFolderPath(MappingConfig.DEFAULT_ROOT),
            moves = moves,
            alreadyOrganized = alreadyOrganized,
            excluded = skipped
        )
    }

    fun externalFor(file: ScannedFile, config: MappingConfig, overrides: Map<String, String>): ExternalDestination? {
        if (overrides.containsKey(file.documentId)) return null
        val chosen = config.categoryOverrides[file.documentId] ?: file.category
        return config.externalDestinations[chosen]
    }

    fun takenKey(dest: String, external: ExternalDestination?): String =
        if (external == null) dest else "ext:${external.treeUri}"

    fun uniqueName(name: String, takenLowercase: Set<String>): String {
        if (name.lowercase() !in takenLowercase) return name
        val dot = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
        val base = name.substring(0, dot)
        val ext = name.substring(dot)
        var index = 1
        while (true) {
            val candidate = "$base ($index)$ext"
            if (candidate.lowercase() !in takenLowercase) return candidate
            index++
        }
    }

    private fun isCandidate(
        file: ScannedFile,
        config: MappingConfig,
        now: Long = System.currentTimeMillis()
    ): Boolean =
        file.canMove &&
            !file.name.startsWith('.') &&
            !isTemporaryDownload(file.name) &&
            now - file.lastModified >= WRITE_GRACE_MS &&
            (config.includeSubfolders || file.relativeDir.isEmpty())
}

private val TEMPORARY_EXTENSIONS = setOf("crdownload", "part", "tmp", "download", "partial")

private const val WRITE_GRACE_MS = 0L

private fun isTemporaryDownload(name: String): Boolean =
    name.substringAfterLast('.', "").lowercase() in TEMPORARY_EXTENSIONS
