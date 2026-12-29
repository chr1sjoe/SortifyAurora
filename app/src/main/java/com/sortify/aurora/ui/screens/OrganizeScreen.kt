package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.glassDialogColor
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.LocalDockPadding
import com.sortify.aurora.ui.components.GlassButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.OrganizeAction
import com.sortify.aurora.domain.PlannedMove
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.ui.label
import androidx.compose.ui.res.stringResource
import com.sortify.aurora.R
import com.sortify.aurora.domain.FolderPreview
import androidx.compose.ui.platform.LocalContext
import com.sortify.aurora.engine.ScanOptionsStore

@Composable
fun OrganizeScreen(vm: AppViewModel, onOpenHistory: () -> Unit = {}) {
    val locations by vm.locations.collectAsStateWithLifecycle()
    val selectedId by vm.selectedId.collectAsStateWithLifecycle()
    val scanResult by vm.scanResult.collectAsStateWithLifecycle()
    val plan by vm.plan.collectAsStateWithLifecycle()
    val config by vm.config.collectAsStateWithLifecycle()
    val run by vm.run.collectAsStateWithLifecycle()
    val excluded by vm.excluded.collectAsStateWithLifecycle()
    val renames by vm.renames.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var externalTarget by remember { mutableStateOf<Category?>(null) }
    externalTarget?.let { category ->
        PathPickerDialog(
            onPick = { path ->
                externalTarget = null
                if (!vm.setExternalDestination(category, path)) {
                    vm.notice(context.getString(R.string.external_no_access))
                }
            },
            onDismiss = { externalTarget = null }
        )
    }
    val selected = locations.firstOrNull { it.id == selectedId }
    val currentPlan = plan

    var action by rememberSaveable { mutableStateOf(vm.defaultAction.value) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<PlannedMove?>(null) }
    var showExclude by remember { mutableStateOf(false) }
    var expandedGroups by remember { mutableStateOf(setOf<String>()) }
    var showConflicts by remember { mutableStateOf(false) }

    val bottomInset = if (currentPlan != null) 96.dp else 16.dp
    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomInset + LocalDockPadding.current),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Heading(stringResource(R.string.title_organize)) }
        item { SourceFilterNotice(vm) }
        item {
            GlassButton(
                onClick = onOpenHistory,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.organize_history)) }
        }

        val resultNow = scanResult
        if (selected != null && resultNow != null) {
            item {
                val saved = remember(selected.id, resultNow) {
                    ScanOptionsStore.load(context, selected.id).excludedFolders
                }
                GlassButton(
                    onClick = { showExclude = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.exclude_folders_button)) }
                if (showExclude) {
                    ExcludeFoldersDialog(
                        folders = folderPaths(resultNow.files.map { it.relativeDir }, saved),
                        initial = saved,
                        onSave = { chosen ->
                            vm.setExcludedFolders(chosen)
                            showExclude = false
                        },
                        onDismiss = { showExclude = false }
                    )
                }
            }
        }

        item {
            SourcePanel(
                vm = vm,
                locations = locations,
                selectedId = selectedId,
                scanned = scanResult != null,
                running = run.running
            )
        }

        if (run.running) {
            item { RunPanel(run = run, onCancel = vm::cancelRun) }
        }
        run.result?.let { result ->
            item { ResultPanel(result = result, onClose = vm::dismissRun) }
        }
        run.error?.let { error ->
            item { MutedText(error) }
        }

        if (currentPlan != null) {
            val totalBytes = currentPlan.moves.sumOf { it.source.size }
            val conflicts = currentPlan.moves.filter { it.renamed && it.source.documentId !in renames }
            val visibleMoves = currentPlan.moves.filter { it.source.documentId !in excluded }

            item { PlanSummary(plan = currentPlan, totalBytes = totalBytes, conflicts = conflicts.size) }
            item {
                ActionPicker(action = action, onChange = { action = it })
            }
            item {
                val existing = remember(scanResult) {
                    FolderPreview.existingFolders(
                        scanResult?.files.orEmpty(),
                        scanResult?.emptyFolders.orEmpty()
                    )
                }
                DestinationPreview(moves = visibleMoves, existing = existing)
            }

            item { SectionLabel(stringResource(R.string.dest_structure)) }
            item {
                FolderField(label = stringResource(R.string.main_folder_label), current = config.rootName) {
                    vm.setRootName(it)
                }
            }
            items(Category.entries) { category ->
                Column {
                    FolderField(label = category.label(), current = config.folderFor(category)) {
                        vm.setFolderName(category, it)
                    }
                    ExternalDestinationRow(
                        current = config.externalDestinations[category],
                        onPick = {
                            externalTarget = category
                        },
                        onClear = { vm.clearExternalDestination(category) }
                    )
                }
            }

            if (conflicts.isNotEmpty()) {
                item { Title(stringResource(R.string.conflicts_title, conflicts.size)) }
                item {
                    Panel {
                        MutedText(stringResource(R.string.conflict_help))
                        TextButton(onClick = { showConflicts = !showConflicts }) {
                            Text(stringResource(if (showConflicts) R.string.list_hide else R.string.list_show))
                        }
                        if (showConflicts) {
                            conflicts.take(20).forEach { move ->
                                MutedText("${move.source.name} → ${move.destName}")
                            }
                            if (conflicts.size > 20) MutedText(stringResource(R.string.and_more, conflicts.size - 20))
                        }
                    }
                }
            }

            item { SectionLabel(stringResource(R.string.plan_list)) }
            visibleMoves.groupBy { it.destDir }.toSortedMap().forEach { (dir, moves) ->
                item(key = "group:$dir") {
                    MoveGroupHeader(
                        dir = dir,
                        count = moves.size,
                        bytes = moves.sumOf { it.source.size },
                        expanded = dir in expandedGroups,
                        onToggle = {
                            expandedGroups = if (dir in expandedGroups) expandedGroups - dir else expandedGroups + dir
                        }
                    )
                }
                if (dir in expandedGroups) {
                    items(moves, key = { "move:${it.source.documentId}" }) { move ->
                        MoveRow(
                            move = move,
                            config = config,
                            renamed = move.source.documentId in renames,
                            onCategory = { category -> vm.setFileCategory(move.source.documentId, category) },
                            onRename = { renaming = move },
                            onExclude = { vm.toggleExcluded(move.source.documentId) }
                        )
                    }
                }
            }

            val excludedFiles = scanResult?.files?.filter { it.documentId in excluded }.orEmpty()
            item {
                GlassButton(
                    onClick = { vm.resetPerFile() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.reset_per_file)) }
            }
            if (excludedFiles.isNotEmpty()) {
                item { Title(stringResource(R.string.excluded_title, excludedFiles.size)) }
                items(excludedFiles, key = { "excluded:${it.documentId}" }) { file ->
                    Panel {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                file.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { vm.toggleExcluded(file.documentId) }) { Text(stringResource(R.string.include)) }
                        }
                    }
                }
            }
        }
    }
    if (currentPlan != null) {
        if (!run.running) {
            OrganizeFooter(
                count = currentPlan.moves.size,
                enabled = currentPlan.moves.isNotEmpty(),
                onStart = { confirm = true }
            )
        }
    }
    }

    if (confirm && currentPlan != null) {
        val count = currentPlan.moves.size
        AlertDialog(
            containerColor = glassDialogColor(),
            onDismissRequest = { confirm = false },
            title = {
                DialogBlurBehind()
                Text(if (action == OrganizeAction.MOVE) stringResource(R.string.move_question, count) else stringResource(R.string.copy_question, count))
            },
            text = {
                MutedText(
                    if (action == OrganizeAction.MOVE) {
                        stringResource(R.string.move_warning)
                    } else {
                        stringResource(R.string.copy_warning)
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    vm.startOrganize(action)
                }) { Text(stringResource(R.string.start)) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    renaming?.let { move ->
        RenameDialog(
            current = renames[move.source.documentId] ?: move.source.name,
            onSave = { name ->
                vm.renameFile(move.source.documentId, name)
                renaming = null
            },
            onDismiss = { renaming = null }
        )
    }
}
