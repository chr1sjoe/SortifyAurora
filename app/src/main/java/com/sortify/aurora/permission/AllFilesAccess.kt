package com.sortify.aurora.permission

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.Settings

enum class AllFilesStatus { NOT_APPLICABLE, GRANTED, NOT_GRANTED }

object AllFilesAccess {
    fun status(): AllFilesStatus = when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R -> AllFilesStatus.NOT_APPLICABLE
        Environment.isExternalStorageManager() -> AllFilesStatus.GRANTED
        else -> AllFilesStatus.NOT_GRANTED
    }

    fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun settingsIntent(@Suppress("UNUSED_PARAMETER") context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
}
