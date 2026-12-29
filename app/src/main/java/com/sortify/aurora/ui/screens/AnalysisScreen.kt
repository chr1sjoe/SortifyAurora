package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.GlassButton
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.domain.IdMethod
import com.sortify.aurora.domain.ScanResult
import com.sortify.aurora.domain.ScannedFile
import com.sortify.aurora.domain.categoryStats
import com.sortify.aurora.ui.AnalysisUi
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.ui.components.GradientButton
import com.sortify.aurora.ui.components.PillChip
import com.sortify.aurora.ui.Destination
import com.sortify.aurora.util.toReadableSize
import com.sortify.aurora.R
import androidx.compose.ui.res.stringResource

private const val LIST_LIMIT = 10

private enum class AnalysisTab(val labelRes: Int) {
    STORAGE(R.string.storage_per_category),
    DUPLICATES(R.string.duplicates),
    PROBLEMS(R.string.broken_files)
}

@Composable
fun AnalysisScreen(vm: AppViewModel, onNavigate: (Destination) -> Unit) {
    val scanResult by vm.scanResult.collectAsStateWithLifecycle()
    val analysis by vm.analysis.collectAsStateWithLifecycle()
    var detail by remember { mutableStateOf<ScannedFile?>(null) }
    var tab by rememberSaveable { mutableStateOf(AnalysisTab.STORAGE) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val result = scanResult
        if (result == null) {
            item {
                EmptyState(
                    title = stringResource(R.string.no_scan_results),
                    message = stringResource(R.string.analysis_intro),
                    actionLabel = stringResource(R.string.open_locations),
                    onAction = { onNavigate(Destination.LOCATIONS) }
                )
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(stringResource(R.string.label_files), result.files.size.toString(), Modifier.weight(1f))
                    StatTile(stringResource(R.string.total), result.totalBytes.toReadableSize(), Modifier.weight(1f))
                }
            }
            if (analysis.running) {
                item {
                    Panel {
                        Title(stringResource(R.string.running))
                        ProgressLine(analysis)
                        GlassButton(
                            onClick = vm::cancelAnalysis,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text(stringResource(R.string.cancel_action)) }
                    }
                }
            }
            analysis.message?.let { message ->
                item { MutedText(message) }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalysisTab.entries.forEach { option ->
                        PillChip(
                            label = stringResource(option.labelRes),
                            selected = tab == option,
                            onClick = { tab = option }
                        )
                    }
                }
            }
            when (tab) {
                AnalysisTab.STORAGE -> {
                    item { StorageSection(result) }
                    item { LargeFilesSection(result) { detail = it } }
                }
                AnalysisTab.DUPLICATES -> {
                    item { DuplicateSection(vm, analysis) { detail = it } }
                }
                AnalysisTab.PROBLEMS -> {
                    item { BrokenSection(vm, analysis) { detail = it } }
                    item { UnknownSection(result) { detail = it } }
                    item { EmptyFoldersSection(result) }
                }
            }
        }
    }

    detail?.let { file ->
        FileDetailDialog(file = file, onDismiss = { detail = null })
    }
}

@Composable
private fun ProgressLine(analysis: AnalysisUi) {
    val fraction = if (analysis.total > 0) analysis.done.toFloat() / analysis.total else 0f
    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
    MutedText(
        if (analysis.total > 0) stringResource(R.string.analysis_checking, analysis.done, analysis.total)
        else stringResource(R.string.preparing)
    )
}

@Composable
private fun StorageSection(result: ScanResult) {
    val stats = result.files.categoryStats().filter { it.count > 0 }
    Panel {
        Title(stringResource(R.string.storage_per_category))
        if (stats.isEmpty()) {
            MutedText(stringResource(R.string.no_files_here))
        } else {
            MutedText(stringResource(R.string.group_stat, result.files.size, result.totalBytes.toReadableSize()))
            CompositionBar(stats)
            stats.forEach { LegendRow(it) }
        }
    }
}

@Composable
private fun LargeFilesSection(result: ScanResult, onOpen: (ScannedFile) -> Unit) {
    val largest = remember(result) { result.files.sortedByDescending { it.size }.take(LIST_LIMIT) }
    Panel {
        Title(stringResource(R.string.largest_files))
        if (largest.isEmpty()) MutedText(stringResource(R.string.no_files))
        largest.forEach { file -> FileRow(file) { onOpen(file) } }
    }
}

@Composable
private fun DuplicateSection(vm: AppViewModel, analysis: AnalysisUi, onOpen: (ScannedFile) -> Unit) {
    Panel {
        Title(stringResource(R.string.duplicates))
        MutedText(stringResource(R.string.duplicates_hint))
        GradientButton(
            text = stringResource(R.string.find_duplicates),
            onClick = vm::findDuplicates,
            enabled = !analysis.running,
            modifier = Modifier.fillMaxWidth()
        )

        val groups = analysis.duplicates
        if (groups != null) {
            if (groups.isEmpty()) {
                MutedText(stringResource(R.string.no_duplicates))
            } else {
                val wasted = groups.sumOf { it.wastedBytes }
                MutedText(stringResource(R.string.duplicate_summary, groups.size, wasted.toReadableSize()))
                groups.take(LIST_LIMIT).forEach { group ->
                    MutedText(stringResource(R.string.copies_per_file, group.files.size, group.sizeBytes.toReadableSize()))
                    group.files.take(5).forEach { file -> FileRow(file) { onOpen(file) } }
                }
                if (groups.size > LIST_LIMIT) {
                    MutedText(stringResource(R.string.showing_first_groups, LIST_LIMIT, groups.size))
                }
            }
        }
    }
}

@Composable
private fun EmptyFoldersSection(result: ScanResult) {
    Panel {
        Title(stringResource(R.string.empty_folders))
        if (result.emptyFolders.isEmpty()) {
            MutedText(stringResource(R.string.no_empty_folders))
        } else {
            MutedText(stringResource(R.string.empty_folders_summary, result.emptyFolders.size))
            result.emptyFolders.take(LIST_LIMIT).forEach { path -> MutedText(path) }
            if (result.emptyFolders.size > LIST_LIMIT) {
                MutedText(stringResource(R.string.showing_first, LIST_LIMIT, result.emptyFolders.size))
            }
        }
    }
}

@Composable
private fun UnknownSection(result: ScanResult, onOpen: (ScannedFile) -> Unit) {
    val unknown = remember(result) { result.files.filter { it.method == IdMethod.NONE } }
    Panel {
        Title(stringResource(R.string.unknown_files))
        MutedText(stringResource(R.string.unknown_hint))
        if (unknown.isEmpty()) {
            MutedText(stringResource(R.string.all_recognized))
        } else {
            MutedText(stringResource(R.string.count_files, unknown.size))
            unknown.take(LIST_LIMIT).forEach { file -> FileRow(file) { onOpen(file) } }
        }
    }
}

@Composable
private fun BrokenSection(vm: AppViewModel, analysis: AnalysisUi, onOpen: (ScannedFile) -> Unit) {
    Panel {
        Title(stringResource(R.string.broken_files))
        MutedText(
            stringResource(R.string.broken_hint)
        )
        GradientButton(
            text = stringResource(R.string.check_files),
            onClick = vm::checkBroken,
            enabled = !analysis.running,
            modifier = Modifier.fillMaxWidth()
        )

        val broken = analysis.broken
        if (broken != null) {
            if (broken.isEmpty()) {
                MutedText(stringResource(R.string.no_broken))
            } else {
                MutedText(stringResource(R.string.problem_files, broken.size))
                broken.take(LIST_LIMIT).forEach { entry ->
                    FileRow(entry.file) { onOpen(entry.file) }
                    MutedText(stringResource(R.string.reason_label, entry.reason))
                }
                if (broken.size > LIST_LIMIT) {
                    MutedText(stringResource(R.string.showing_first, LIST_LIMIT, broken.size))
                }
            }
        }
    }
}
