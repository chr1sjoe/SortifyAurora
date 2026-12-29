package com.sortify.aurora.permission

import com.sortify.aurora.R
import com.sortify.aurora.util.AppStrings

object AccessNotes {
    private val restrictedFragments = listOf("android/data", "android/obb")

    fun restrictionFor(displayPath: String): String? {
        val path = displayPath.replace('\\', '/').lowercase()
        return if (restrictedFragments.any { path.contains(it) }) {
            AppStrings.get(R.string.access_restricted)
        } else {
            null
        }
    }
}
