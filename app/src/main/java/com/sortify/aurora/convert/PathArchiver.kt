package com.sortify.aurora.convert

import com.sortify.aurora.R
import com.sortify.aurora.util.AppStrings
import java.io.File

enum class ArchiveType { SEVEN_Z, ZIP }

object PathArchiver {
    fun create(entries: List<ArchiveEntry>, dest: File, type: ArchiveType, level: Int, password: String?) {
        require(entries.isNotEmpty()) { AppStrings.get(R.string.archive_none_selected) }
        require(!dest.exists()) { AppStrings.get(R.string.archive_name_taken) }
        when (type) {
            ArchiveType.SEVEN_Z -> EncryptedSevenZip.create(entries, dest, password, level)
            ArchiveType.ZIP -> {
                require(entries.none { it.isDirectory }) { AppStrings.get(R.string.archive_zip_folders) }
                val files = entries.map { it.file }
                if (password.isNullOrEmpty()) {
                    ArchiveTools.zipFiles(files, dest)
                } else {
                    EncryptedZip.create(files, dest, level, password)
                }
            }
        }
    }
}
