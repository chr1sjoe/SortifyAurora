package com.sortify.aurora.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.material3.Checkbox
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.ui.components.glassDialogColor

@Composable
fun TransferProgressDialog(percent: Int, onCancel: () -> Unit) {
    var cancelling by remember { mutableStateOf(false) }
    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = {},
        text = {
            Column {
                Text("$percent%")
                LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = !cancelling, onClick = {
                cancelling = true
                onCancel()
            }) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun ReportDialog(title: String, lines: List<String>, onDismiss: () -> Unit) {
    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                lines.take(100).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.float_close)) } }
    )
}


class Conflict(val name: String, val sourceInfo: String, val targetInfo: String)

enum class CollisionChoice { SKIP, KEEP_BOTH, REPLACE }

@Composable
fun CollisionDialog(conflict: Conflict, onChoose: (CollisionChoice, Boolean) -> Unit, onDismiss: () -> Unit) {
    var all by remember(conflict) { mutableStateOf(false) }
    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.op_collision_title)) },
        text = {
            Column {
                Text(conflict.name)
                Text(stringResource(R.string.op_source, conflict.sourceInfo), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.op_existing, conflict.targetInfo), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.op_replace_note), style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = all, onCheckedChange = { all = it })
                    Text(stringResource(R.string.op_apply_all))
                }
                listOf(
                    CollisionChoice.REPLACE to R.string.op_replace,
                    CollisionChoice.KEEP_BOTH to R.string.op_keep_both,
                    CollisionChoice.SKIP to R.string.op_skip
                ).forEach { (choice, label) ->
                    TextButton(modifier = Modifier.fillMaxWidth(), onClick = { onChoose(choice, all) }) {
                        Text(stringResource(label))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
