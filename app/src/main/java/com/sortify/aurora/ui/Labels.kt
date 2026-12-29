package com.sortify.aurora.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.sortify.aurora.domain.BatchState
import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.IdMethod
import com.sortify.aurora.domain.RecordStatus
import com.sortify.aurora.ui.theme.LocalSortifyDark
import com.sortify.aurora.R
import com.sortify.aurora.util.AppStrings

fun Category.label(): String = when (this) {
    Category.DOCUMENTS -> AppStrings.get(R.string.cat_documents)
    Category.IMAGES -> AppStrings.get(R.string.cat_images)
    Category.VIDEOS -> AppStrings.get(R.string.cat_videos)
    Category.AUDIO -> AppStrings.get(R.string.cat_audio)
    Category.ARCHIVES -> AppStrings.get(R.string.cat_archives)
    Category.APPLICATIONS -> AppStrings.get(R.string.cat_applications)
    Category.PROGRAMMING -> AppStrings.get(R.string.cat_programming)
    Category.OTHERS -> AppStrings.get(R.string.cat_other)
}

@Composable
fun Category.categoryColor(): Color {
    val dark = LocalSortifyDark.current
    return if (dark) {
        when (this) {
            Category.DOCUMENTS -> Color(0xFF5B9BFF)
            Category.IMAGES -> Color(0xFF5CC28A)
            Category.VIDEOS -> Color(0xFFF07167)
            Category.AUDIO -> Color(0xFFF2B84B)
            Category.ARCHIVES -> Color(0xFFA78BFA)
            Category.APPLICATIONS -> Color(0xFF4CC9F0)
            Category.PROGRAMMING -> Color(0xFFF78FB3)
            Category.OTHERS -> Color(0xFF8A9099)
        }
    } else {
        when (this) {
            Category.DOCUMENTS -> Color(0xFF1F6FE5)
            Category.IMAGES -> Color(0xFF1E8E52)
            Category.VIDEOS -> Color(0xFFC7372B)
            Category.AUDIO -> Color(0xFF9A6A00)
            Category.ARCHIVES -> Color(0xFF6D42D0)
            Category.APPLICATIONS -> Color(0xFF0A7FA6)
            Category.PROGRAMMING -> Color(0xFFB0306A)
            Category.OTHERS -> Color(0xFF5E646E)
        }
    }
}

fun RecordStatus.label(): String = when (this) {
    RecordStatus.PENDING -> AppStrings.get(R.string.rec_pending)
    RecordStatus.COPIED -> AppStrings.get(R.string.rec_copied)
    RecordStatus.DONE -> AppStrings.get(R.string.state_done)
    RecordStatus.PARTIAL -> AppStrings.get(R.string.rec_partial)
    RecordStatus.FAILED -> AppStrings.get(R.string.state_failed)
    RecordStatus.UNDONE -> AppStrings.get(R.string.state_cancelled)
}

fun BatchState.label(): String = when (this) {
    BatchState.RUNNING -> AppStrings.get(R.string.state_running)
    BatchState.COMPLETED -> AppStrings.get(R.string.state_done)
    BatchState.CANCELLED -> AppStrings.get(R.string.state_cancelled)
    BatchState.FAILED -> AppStrings.get(R.string.state_failed)
    BatchState.INTERRUPTED -> AppStrings.get(R.string.state_interrupted)
    BatchState.UNDONE -> AppStrings.get(R.string.state_undone)
    BatchState.UNDO_PARTIAL -> AppStrings.get(R.string.state_undo_partial)
}

fun IdMethod.label(): String = when (this) {
    IdMethod.EXTENSION -> AppStrings.get(R.string.id_extension)
    IdMethod.MIME -> AppStrings.get(R.string.id_mime)
    IdMethod.MAGIC -> AppStrings.get(R.string.id_magic)
    IdMethod.NONE -> AppStrings.get(R.string.id_none)
}
