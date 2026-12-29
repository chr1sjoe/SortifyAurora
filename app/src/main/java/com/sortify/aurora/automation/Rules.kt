package com.sortify.aurora.automation

import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.MappingConfig
import com.sortify.aurora.domain.ScannedFile
import com.sortify.aurora.domain.asFolderPath
import com.sortify.aurora.domain.asPathSegment

data class RuleConditions(
    val extensions: Set<String> = emptySet(),
    val nameContains: String = "",
    val minSizeBytes: Long = 0L,
    val maxSizeBytes: Long = Long.MAX_VALUE,
    val mimePrefixes: Set<String> = emptySet(),
    val categories: Set<Category> = emptySet(),
    val olderThanDays: Int = 0,
    val newerThanDays: Int = 0
)

data class Rule(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val priority: Int,
    val conditions: RuleConditions,
    val destination: String,
    val locationIds: Set<Long> = emptySet()
) {
    fun appliesTo(locationId: Long): Boolean = locationIds.isEmpty() || locationId in locationIds
}

object RuleEngine {
    private const val DAY_MS = 86_400_000L

    fun match(file: ScannedFile, rules: List<Rule>, now: Long = System.currentTimeMillis()): Rule? =
        rules.filter { it.enabled && matches(file, it.conditions, now) }
            .minWithOrNull(compareBy<Rule> { it.priority }.thenBy { it.id })

    fun matches(file: ScannedFile, c: RuleConditions, now: Long = System.currentTimeMillis()): Boolean {
        val ext = file.name.substringAfterLast('.', "").lowercase()
        if (c.extensions.isNotEmpty() && ext !in c.extensions) return false
        if (c.nameContains.isNotBlank() && !file.name.contains(c.nameContains, ignoreCase = true)) return false
        if (c.mimePrefixes.isNotEmpty() && c.mimePrefixes.none { file.mime.startsWith(it, ignoreCase = true) }) {
            return false
        }
        if (c.categories.isNotEmpty() && file.category !in c.categories) return false
        if (c.olderThanDays > 0 || c.newerThanDays > 0) {
            if (file.lastModified <= 0L) return false
            val age = now - file.lastModified
            if (c.olderThanDays > 0 && age < c.olderThanDays * DAY_MS) return false
            if (c.newerThanDays > 0 && age > c.newerThanDays * DAY_MS) return false
        }
        return file.size >= c.minSizeBytes && file.size <= c.maxSizeBytes
    }

    fun destinationPath(rule: Rule, rootName: String = MappingConfig.DEFAULT_ROOT): String {
        val root = rootName.asFolderPath(MappingConfig.DEFAULT_ROOT)
        val segments = rule.destination.split('/')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { it.asPathSegment("Lainnya") }
        return (listOf(root) + segments).joinToString("/")
    }
}
