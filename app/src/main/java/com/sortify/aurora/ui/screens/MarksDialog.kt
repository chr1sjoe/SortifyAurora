package com.sortify.aurora.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.engine.FileMarks
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.glassDialogColor

@Composable
fun MarksDialog(key: String, onOpen: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var paths by remember(key) { mutableStateOf(FileMarks.list(context, key)) }
    val favorites = key == FileMarks.FAVORITES

    fun update(next: List<String>) {
        FileMarks.save(context, key, next)
        paths = next
    }

    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = onDismiss,
        title = {
            DialogBlurBehind()
            Text(stringResource(if (favorites) R.string.marks_favorites else R.string.marks_recent))
        },
        text = {
            if (paths.isEmpty()) {
                Text(stringResource(R.string.marks_empty))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(paths, key = { it }) { path ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { onOpen(path) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(path.substringAfterLast('/'), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (com.sortify.aurora.fs.StoragePaths.isRestricted(path) || java.io.File(path).exists()) path.substringBeforeLast('/')
                                    else stringResource(R.string.marks_missing),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = { update(paths - path) }) {
                                Text(stringResource(R.string.marks_remove))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.float_close)) } },
        dismissButton = {
            if (!favorites && paths.isNotEmpty()) {
                TextButton(onClick = { update(emptyList()) }) { Text(stringResource(R.string.marks_clear)) }
            }
        }
    )
}
