package com.sortify.aurora.engine

import com.sortify.aurora.R
import com.sortify.aurora.domain.BatchState
import com.sortify.aurora.util.AppStrings

data class ScanProgress(val filesFound: Int, val foldersVisited: Int, val currentFolder: String)

data class MoveProgress(val processed: Int, val total: Int, val currentName: String)

data class BatchResult(
    val batchId: Long,
    val state: BatchState,
    val done: Int,
    val partial: Int,
    val failed: Int,
    val renamed: Int,
    val error: String? = null
)

data class UndoResult(
    val batchId: Long,
    val state: BatchState,
    val restored: Int,
    val copiesRemoved: Int,
    val failed: Int,
    val messages: List<String>
)

object NameRules {
    private const val MAX_LENGTH = 200

    fun validate(raw: String): String? {
        val name = raw.trim()
        return when {
            name.isEmpty() -> AppStrings.get(R.string.name_empty)
            name == "." || name == ".." -> AppStrings.get(R.string.name_invalid)
            name.any { it == '/' || it == '\\' || it == '\u0000' } -> AppStrings.get(R.string.name_bad_chars)
            name.length > MAX_LENGTH -> AppStrings.get(R.string.name_too_long)
            else -> null
        }
    }
}
