package com.sortify.aurora.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.engine.TrashEntry
import com.sortify.aurora.engine.TrashStore
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.glassDialogColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal fun volumeRoots(context: android.content.Context): List<File> =
    context.getExternalFilesDirs(null).filterNotNull().map { File(it.path.substringBefore("/Android/")) }

@Composable
fun TrashDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<TrashEntry>?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var purging by remember { mutableStateOf<TrashEntry?>(null) }
    var busy by remember { mutableStateOf(false) }
    var version by remember { mutableStateOf(0) }
    var percent by remember { mutableStateOf<Int?>(null) }
    val failed = stringResource(R.string.trash_failed)
    val restoredAs = stringResource(R.string.trash_restored)

    LaunchedEffect(version) {
        entries = withContext(Dispatchers.IO) { volumeRoots(context).flatMap(TrashStore::list) }
    }

    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = onDismiss,
        title = { DialogBlurBehind(); Text(stringResource(R.string.trash_title)) },
        text = {
            Column {
                status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                if (entries?.isEmpty() == true) Text(stringResource(R.string.marks_empty))
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(entries.orEmpty(), key = { it.folder.path }) { entry ->
                        Column {
                            Text(entry.item.name)
                            Text(entry.origin, style = MaterialTheme.typography.bodySmall)
                            Row {
                                TextButton(enabled = !busy, onClick = {
                                    busy = true
                                    percent = 0
                                    scope.launch {
                                        val target = withContext(Dispatchers.IO) { TrashStore.restore(entry) }
                                        status = if (target == null) failed else "$restoredAs ${target.path}"
                                        percent = null
                                        busy = false
                                        version++
                                    }
                                }) { Text(stringResource(R.string.trash_restore)) }
                                TextButton(enabled = !busy, onClick = { purging = entry }) {
                                    Text(stringResource(R.string.trash_purge))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.float_close)) } }
    )

    percent?.let { ProgressPercentDialog(it) }

    purging?.let { entry ->
        AlertDialog(
            containerColor = glassDialogColor(),
            onDismissRequest = { purging = null },
            title = { Text(stringResource(R.string.trash_purge)) },
            text = { Text(stringResource(R.string.path_confirm_delete_body, entry.item.name)) },
            confirmButton = {
                TextButton(onClick = {
                    purging = null
                    busy = true
                    percent = 0
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { TrashStore.delete(entry) { percent = it } }
                        status = if (ok) null else failed
                        percent = null
                        busy = false
                        version++
                    }
                }) { Text(stringResource(R.string.trash_purge)) }
            },
            dismissButton = { TextButton(onClick = { purging = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
internal fun ProgressPercentDialog(percent: Int) {
    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = {},
        text = {
            Column {
                Text("$percent%")
                LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {}
    )
}
