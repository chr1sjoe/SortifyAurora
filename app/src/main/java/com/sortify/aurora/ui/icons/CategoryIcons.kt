package com.sortify.aurora.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import com.sortify.aurora.domain.Category

fun Category.icon(): ImageVector = when (this) {
    Category.DOCUMENTS -> SortifyIcons.Document
    Category.IMAGES -> SortifyIcons.Image
    Category.VIDEOS -> SortifyIcons.Video
    Category.AUDIO -> SortifyIcons.Audio
    Category.ARCHIVES -> SortifyIcons.Archive
    Category.APPLICATIONS -> SortifyIcons.Package
    Category.PROGRAMMING -> SortifyIcons.Code
    Category.OTHERS -> SortifyIcons.Folder
}
