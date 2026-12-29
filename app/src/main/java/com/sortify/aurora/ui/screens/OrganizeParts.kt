package com.sortify.aurora.ui.screens

import androidx.compose.ui.draw.clip
import com.sortify.aurora.ui.components.glassDialogColor
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.LocalDockPadding
import com.sortify.aurora.ui.components.GlassButton
import com.sortify.aurora.ui.components.PillChip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.MappingConfig
import com.sortify.aurora.domain.OrganizeAction
import com.sortify.aurora.domain.OrganizePlan
import com.sortify.aurora.domain.PlannedMove
import com.sortify.aurora.engine.BatchResult
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.ui.components.GradientButton
import com.sortify.aurora.ui.RunUi
import com.sortify.aurora.ui.categoryColor
import com.sortify.aurora.ui.label
import com.sortify.aurora.util.toReadableSize
import androidx.compose.ui.res.stringResource
import com.sortify.aurora.R
import com.sortify.aurora.domain.FolderPreview
import androidx.compose.foundation.layout.padding
import com.sortify.aurora.domain.ExternalDestination
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.clickable
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxHeight
import com.sortify.aurora.data.WatchedLocationEntity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.Color
import com.sortify.aurora.ui.components.glass
import com.sortify.aurora.ui.theme.LocalSortifyDark

@Composable
internal fun BoxScope.OrganizeFooter(count: Int, enabled: Boolean, onStart: () -> Unit) {
    GradientButton(
        text = stringResource(R.string.organize_start, count),
        onClick = onStart,
        enabled = enabled,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = LocalDockPadding.current)
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    )
}

@Composable
internal fun PlanSummary(plan: OrganizePlan, totalBytes: Long, conflicts: Int) {
    Panel {
        Title(stringResource(R.string.summary))
        MutedText(stringResource(R.string.summary_process, plan.moves.size, totalBytes.toReadableSize()))
        MutedText(stringResource(R.string.summary_skipped, plan.alreadyOrganized, plan.excluded))
        MutedText(stringResource(R.string.organize_root, plan.rootName))
        if (conflicts > 0) MutedText(stringResource(R.string.conflicts_count, conflicts))
    }
}

@Composable
internal fun ActionPicker(action: OrganizeAction, onChange: (OrganizeAction) -> Unit) {
    Panel {
        Title(stringResource(R.string.operation_type))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillChip(
                label = stringResource(R.string.copy_safe),
                selected = action == OrganizeAction.COPY,
                onClick = { onChange(OrganizeAction.COPY) }
            )
            PillChip(
                label = stringResource(R.string.move_action),
                selected = action == OrganizeAction.MOVE,
                onClick = { onChange(OrganizeAction.MOVE) }
            )
        }
        MutedText(
            if (action == OrganizeAction.MOVE) {
                stringResource(R.string.move_info)
            } else {
                stringResource(R.string.copy_info)
            }
        )
    }
}

@Composable
internal fun RunPanel(run: RunUi, onCancel: () -> Unit) {
    Panel {
        Title(stringResource(R.string.running))
        val p = run.progress
        val fraction = if (p == null || p.total == 0) 0f else p.processed.toFloat() / p.total
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
        MutedText(if (p == null) stringResource(R.string.preparing) else stringResource(R.string.progress_of, p.processed, p.total, p.currentName))
        TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel_action)) }
    }
}

@Composable
internal fun ResultPanel(result: BatchResult, onClose: () -> Unit) {
    Panel {
        Title(stringResource(R.string.result_title, result.state.label()))
        MutedText(
            stringResource(R.string.result_summary, result.done, result.partial, result.failed, result.renamed)
        )
        result.error?.let { MutedText(it) }
        MutedText(stringResource(R.string.undo_hint))
        TextButton(onClick = onClose) { Text(stringResource(R.string.close)) }
    }
}

@Composable
internal fun FolderField(label: String, current: String, onApply: (String) -> Unit) {
    var text by remember(current) { mutableStateOf(current) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onApply(text) }),
        supportingText = { MutedText(stringResource(R.string.keyboard_apply)) },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun MoveRow(
    move: PlannedMove,
    config: MappingConfig,
    renamed: Boolean,
    onCategory: (Category?) -> Unit,
    onRename: () -> Unit,
    onExclude: () -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val current = config.categoryOverrides[move.source.documentId] ?: move.source.category

    Panel {
        Text(
            move.source.name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        MutedText(
            "→ ${move.destDir}/${move.destName}" +
                (if (move.renamed) " " + stringResource(R.string.renamed_system) else "") +
                (if (renamed) " " + stringResource(R.string.renamed_user) else "")
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(current.categoryColor(), CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(current.label(), modifier = Modifier.weight(1f))
            TextButton(onClick = { open = true }) { Text(stringResource(R.string.change_category)) }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.automatic)) },
                onClick = {
                    onCategory(null)
                    open = false
                }
            )
            Category.entries.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.label()) },
                    onClick = {
                        onCategory(category)
                        open = false
                    }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onRename, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.rename)) }
            TextButton(onClick = onExclude, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.exclude)) }
        }
    }
}

@Composable
internal fun RenameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = onDismiss,
        title = { DialogBlurBehind(); Text(stringResource(R.string.rename_file_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.new_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                MutedText(stringResource(R.string.rename_hint))
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
internal fun DestinationPreview(moves: List<PlannedMove>, existing: Set<String>) {
    val nodes = remember(moves, existing) { FolderPreview.nodes(moves, existing) }
    Panel {
        Title(stringResource(R.string.preview_title))
        if (moves.isEmpty()) {
            MutedText(stringResource(R.string.preview_empty))
        } else {
            MutedText(stringResource(R.string.preview_new_count, nodes.count { it.isNew }))
            nodes.forEach { node ->
                val depth = node.path.count { it == '/' }
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp).padding(start = (depth * 16).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        node.path.substringAfterLast('/'),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    MutedText(
                        stringResource(R.string.group_stat, node.files, node.bytes.toReadableSize()) +
                            (if (node.isNew) " · " + stringResource(R.string.preview_new_tag) else "")
                    )
                }
            }
        }
    }
}

@Composable
internal fun ExternalDestinationRow(current: ExternalDestination?, onPick: () -> Unit, onClear: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            MutedText(
                if (current == null) stringResource(R.string.external_inside_root)
                else stringResource(R.string.external_outside, current.label)
            )
        }
        TextButton(onClick = onPick) { Text(stringResource(R.string.external_pick)) }
        if (current != null) {
            TextButton(onClick = onClear) { Text(stringResource(R.string.external_reset)) }
        }
    }
}

internal fun folderPaths(relDirs: List<String>, saved: Set<String>): List<String> {
    val all = sortedSetOf<String>()
    relDirs.forEach { dir ->
        if (dir.isNotEmpty()) {
            var path = ""
            dir.split('/').forEach { part ->
                path = if (path.isEmpty()) part else "$path/$part"
                all.add(path)
            }
        }
    }
    all.addAll(saved)
    return all.toList()
}

@Composable
internal fun ExcludeFoldersDialog(
    folders: List<String>,
    initial: Set<String>,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var chosen by remember(folders, initial) { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    val shown = remember(folders, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) folders else folders.filter { it.lowercase().contains(q) }
    }
    Dialog(onDismissRequest = onDismiss) {
        DialogBlurBehind()
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.8f)
                .glass(RoundedCornerShape(28.dp), LocalSortifyDark.current, emphasis = true)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.exclude_folders_title), style = MaterialTheme.typography.titleMedium)
                MutedText(stringResource(R.string.exclude_folders_hint))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.exclude_search)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { chosen = chosen + shown }) {
                        Text(stringResource(R.string.exclude_select_all))
                    }
                    TextButton(onClick = { chosen = emptySet() }) {
                        Text(stringResource(R.string.exclude_clear_all))
                    }
                    Spacer(Modifier.weight(1f))
                    MutedText(stringResource(R.string.exclude_selected_count, chosen.size))
                }
                if (folders.isEmpty()) {
                    MutedText(stringResource(R.string.exclude_folders_empty))
                }
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    items(shown, key = { it }) { path ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(12.dp)).clickable { chosen = if (path in chosen) chosen - path else chosen + path },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = path in chosen, onCheckedChange = null)
                            Text(
                                path,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    TextButton(onClick = { onSave(chosen) }) { Text(stringResource(R.string.exclude_folders_save)) }
                }
            }
        }
    }
}

@Composable
internal fun MoveGroupHeader(dir: String, count: Int, bytes: Long, expanded: Boolean, onToggle: () -> Unit) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    dir,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MutedText(stringResource(R.string.plan_group_count, count, bytes.toReadableSize()))
            }
            TextButton(onClick = onToggle) {
                Text(stringResource(if (expanded) R.string.list_hide else R.string.list_show))
            }
        }
    }
}

@Composable
internal fun SourceFilterNotice(vm: AppViewModel) {
    val filter by vm.sourceFilter.collectAsStateWithLifecycle()
    val current = filter ?: return
    Panel {
        MutedText(stringResource(R.string.organize_source_files, current.uris.size))
        TextButton(onClick = { vm.clearSourceFilter() }) {
            Text(stringResource(R.string.organize_source_clear))
        }
    }
}

@Composable
internal fun SourcePanel(
    vm: AppViewModel,
    locations: List<WatchedLocationEntity>,
    selectedId: Long?,
    scanned: Boolean,
    running: Boolean
) {
    var picking by remember { mutableStateOf(false) }
    var awaitingScan by remember { mutableStateOf(false) }
    val selected = locations.firstOrNull { it.id == selectedId }

    LaunchedEffect(selectedId) {
        if (awaitingScan && selectedId != null) {
            awaitingScan = false
            vm.scanSelected()
        }
    }

    Panel {
        Title(stringResource(R.string.organize_source_title))
        if (locations.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                locations.forEach { loc ->
                    FilterChip(
                        selected = loc.id == selectedId,
                        onClick = { vm.select(loc.id) },
                        label = { Text(loc.displayPath, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }
        GlassButton(
            onClick = { picking = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(stringResource(R.string.organize_pick_folder)) }
        if (selected != null && !scanned && !running) {
            GlassButton(primary = true, 
                onClick = { vm.scanSelected() },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.organize_scan_now)) }
        }
    }

    if (picking) {
        PathPickerDialog(
            onPick = { path ->
                picking = false
                awaitingScan = true
                vm.addPathLocation(path)
            },
            onDismiss = { picking = false }
        )
    }
}
