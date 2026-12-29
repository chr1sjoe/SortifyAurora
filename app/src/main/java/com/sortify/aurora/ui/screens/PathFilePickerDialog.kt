package com.sortify.aurora.ui.screens

import androidx.compose.foundation.shape.RoundedCornerShape
import com.sortify.aurora.ui.components.glassDialogColor
import com.sortify.aurora.ui.components.DialogBlurBehind
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import com.sortify.aurora.ui.icons.SortifyIcons
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.fs.FsEntry
import com.sortify.aurora.fs.PathAccess
import com.sortify.aurora.util.toReadableSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PathFilePickerDialog(
    startPath: String,
    multi: Boolean,
    accept: (String) -> Boolean,
    onPick: (List<File>) -> Unit,
    onDismiss: () -> Unit
) {
    var current by remember { mutableStateOf(startPath) }
    var entries by remember { mutableStateOf<List<FsEntry>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var chosen by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(current) {
        loading = true
        entries = withContext(Dispatchers.IO) { runCatching { PathAccess.browse(current) }.getOrNull() }
        loading = false
    }

    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = onDismiss,
        title = { DialogBlurBehind(); Text(current, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (current != "/") {
                    TextButton(onClick = { current = File(current).parent ?: "/" }) {
                        Text(stringResource(R.string.path_pick_up))
                    }
                }
                val list = entries
                when {
                    !PathAccess.hasDirectAccess() -> MutedText(stringResource(R.string.path_pick_no_access))
                    loading -> MutedText(stringResource(R.string.path_pick_loading))
                    list == null -> MutedText(stringResource(R.string.path_pick_unreadable))
                    list.isEmpty() -> MutedText(stringResource(R.string.files_empty_folder))
                    else -> LazyColumn {
                        items(list) { entry ->
                            if (entry.isDirectory) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp)).clickable { current = entry.path },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        entry.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                val allowed = accept(entry.name)
                                val isChosen = entry.path in chosen
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .background(if (isChosen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                        .clip(RoundedCornerShape(12.dp)).clickable(enabled = allowed) {
                                        chosen = when {
                                            !multi -> setOf(entry.path)
                                            isChosen -> chosen - entry.path
                                            else -> chosen + entry.path
                                        }
                                    },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (multi) {
                                        Checkbox(checked = isChosen, onCheckedChange = null, enabled = allowed)
                                    } else if (isChosen) {
                                        Icon(
                                            SortifyIcons.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp).padding(start = 4.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.padding(start = 4.dp)) {
                                        Text(
                                            entry.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        MutedText(
                                            if (allowed) entry.size.toReadableSize()
                                            else entry.size.toReadableSize() + " · " + stringResource(R.string.kind_unsupported)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onPick(chosen.map { File(it) }) },
                enabled = chosen.isNotEmpty()
            ) { Text(stringResource(R.string.pick_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
