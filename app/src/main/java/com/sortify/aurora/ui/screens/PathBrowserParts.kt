package com.sortify.aurora.ui.screens

import android.os.StatFs
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.items
import com.sortify.aurora.ui.icons.SortifyIcons
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.sortify.aurora.R
import com.sortify.aurora.convert.ArchiveEntry
import com.sortify.aurora.convert.collectEntriesFromDirectory
import com.sortify.aurora.fs.FsEntry
import com.sortify.aurora.util.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.foundation.layout.size

internal fun parentOf(path: String): String = path.substringBeforeLast('/').ifEmpty { FS_ROOT }

internal fun sortEntries(list: List<FsEntry>, key: Int, desc: Boolean): List<FsEntry> {
    val byName = compareBy<FsEntry> { it.name.lowercase() }
    val comparator: Comparator<FsEntry> = when (key) {
        SORT_SIZE -> compareBy<FsEntry> { it.size }.then(byName)
        SORT_TYPE -> compareBy<FsEntry> { it.name.substringAfterLast('.', "").lowercase() }.then(byName)
        SORT_DATE -> compareBy<FsEntry> { it.lastModified }.then(byName)
        else -> byName
    }
    val folders = list.filter { it.isDirectory }.sortedWith(byName).let { if (desc) it.reversed() else it }
    val files = list.filter { !it.isDirectory }.sortedWith(if (desc) comparator.reversed() else comparator)
    return folders + files
}

internal fun storageOf(path: String): Pair<Long, Long>? = runCatching {
    val stat = StatFs(path)
    stat.availableBytes to stat.totalBytes
}.getOrNull()

internal fun archiveEntries(items: List<FsEntry>): List<ArchiveEntry> =
    items.flatMap { item ->
        val file = File(item.path)
        if (item.isDirectory) {
            listOf(ArchiveEntry(file, item.name, isDirectory = true)) +
                collectEntriesFromDirectory(file).map { it.copy(archivePath = "${item.name}/${it.archivePath}") }
        } else {
            listOf(ArchiveEntry(file, item.name))
        }
    }

internal suspend fun runAll(items: List<FsEntry>, singleFailMessage: Int, action: (FsEntry) -> Boolean): String {
    val okCount = withContext(Dispatchers.IO) { items.count { action(it) } }
    return when {
        items.size == 1 && okCount == 1 -> AppStrings.get(R.string.path_op_done)
        items.size == 1 -> AppStrings.get(singleFailMessage)
        else -> AppStrings.get(R.string.path_bulk_done, okCount, items.size)
    }
}

@Composable
internal fun FileMenu(
    name: String,
    canOpen: Boolean,
    onOpen: () -> Unit,
    canOpenArchive: Boolean,
    onOpenArchive: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onRename: () -> Unit,
    onCopy: () -> Unit,
    onOrganize: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember(name) { mutableStateOf(false) }
    Box {
        CircleIconButton(SortifyIcons.MoreVert, label = stringResource(R.string.path_action_more), onClick = { expanded = true })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (canOpen) {
                if (onEdit != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.path_action_edit_text)) },
                        onClick = { expanded = false; onEdit() }
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.open_file)) },
                    onClick = { expanded = false; onOpen() }
                )
            }
            if (canOpenArchive) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.archive_open)) },
                    onClick = { expanded = false; onOpenArchive() }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.path_action_rename)) },
                onClick = { expanded = false; onRename() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.path_action_copy)) },
                onClick = { expanded = false; onCopy() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.path_action_organize)) },
                onClick = { expanded = false; onOrganize() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.path_action_compress)) },
                onClick = { expanded = false; onArchive() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.path_action_delete)) },
                onClick = { expanded = false; onDelete() }
            )
        }
    }
}

internal fun sameListing(a: List<FsEntry>?, b: List<FsEntry>): Boolean =
    a != null && a.size == b.size && a.indices.all { i ->
        a[i].path == b[i].path && a[i].size == b[i].size && a[i].isDirectory == b[i].isDirectory
    }
