package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.glassDialogColor
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.GlassButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.R
import com.sortify.aurora.data.OrganizeBatchEntity
import com.sortify.aurora.domain.BatchState
import com.sortify.aurora.domain.RecordStatus
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.ui.components.GlassCard
import com.sortify.aurora.ui.label
import com.sortify.aurora.util.toDateTime

private const val MAX_RECORDS_SHOWN = 200

@Composable
fun HistoryScreen(vm: AppViewModel) {
    val batches by vm.batches.collectAsStateWithLifecycle()
    val conversions by vm.convertHistory.collectAsStateWithLifecycle()
    var undoTarget by remember { mutableStateOf<OrganizeBatchEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Heading(stringResource(R.string.history_title)) }
        item { MutedText(stringResource(R.string.history_intro)) }
        if (batches.isEmpty()) {
            item { MutedText(stringResource(R.string.no_history)) }
        }
        items(batches, key = { it.id }) { batch ->
            BatchCard(batch = batch, vm = vm, onUndo = { undoTarget = batch })
        }
        item { SectionLabel(stringResource(R.string.convert_history)) }
        if (conversions.isEmpty()) {
            item { MutedText(stringResource(R.string.no_conversions)) }
        }
        items(conversions.take(MAX_RECORDS_SHOWN)) { record ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    record.sourceName,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MutedText("${record.target} · " + (if (record.ok) record.outputName else record.message) + " · ${record.at.toDateTime()}")
            }
        }
    }

    undoTarget?.let { target ->
        AlertDialog(
            containerColor = glassDialogColor(),
            onDismissRequest = { undoTarget = null },
            title = { DialogBlurBehind(); Text(stringResource(R.string.undo_title)) },
            text = { MutedText(stringResource(R.string.undo_body)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.undo(target.id)
                    undoTarget = null
                }) { Text(stringResource(R.string.cancel_action)) }
            },
            dismissButton = {
                TextButton(onClick = { undoTarget = null }) { Text(stringResource(R.string.close)) }
            }
        )
    }
}

@Composable
private fun BatchCard(batch: OrganizeBatchEntity, vm: AppViewModel, onUndo: () -> Unit) {
    var expanded by rememberSaveable(batch.id) { mutableStateOf(false) }
    val state = BatchState.valueOf(batch.state)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .springClickable { expanded = !expanded },
        shape = MaterialTheme.shapes.medium
    ) {
        Text(
            stringResource(R.string.batch_files, batch.rootName, batch.plannedCount),
            style = MaterialTheme.typography.titleSmall
        )
        MutedText("${batch.startedAt.toDateTime()} · ${state.label()}")

        if (expanded) {
            val records by remember(batch.id) { vm.recordsOf(batch.id) }
                .collectAsStateWithLifecycle(initialValue = emptyList())

            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MutedText(stringResource(R.string.records_count, records.size))
                records.take(MAX_RECORDS_SHOWN).forEach { record ->
                    val detail = record.message?.let { " · $it" }.orEmpty()
                    MutedText(
                        "${record.sourceName} → ${record.destName ?: "-"} · " +
                            "${RecordStatus.valueOf(record.status).label()}$detail"
                    )
                }
                if (records.size > MAX_RECORDS_SHOWN) {
                    MutedText(stringResource(R.string.showing_first, MAX_RECORDS_SHOWN, records.size))
                }
                if (state != BatchState.RUNNING && state != BatchState.UNDONE) {
                    GlassButton(
                        onClick = onUndo,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.undo_organize)) }
                }
            }
        }
    }
}
