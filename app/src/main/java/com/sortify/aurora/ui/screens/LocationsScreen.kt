package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.glassDialogColor
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.GlassButton
import com.sortify.aurora.ui.components.GradientButton
import com.sortify.aurora.ui.components.PillChip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.sortify.aurora.ui.icons.SortifyIcons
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.data.WatchedLocationEntity
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.ui.ScanUi
import com.sortify.aurora.util.toDateTime
import com.sortify.aurora.util.toReadableSize
import androidx.compose.ui.res.stringResource
import com.sortify.aurora.R
import com.sortify.aurora.engine.ScanOptions
import com.sortify.aurora.engine.ScanOptionsStore
import com.sortify.aurora.engine.parseExcludedFolders
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import com.sortify.aurora.ui.components.frostedGlass
import com.sortify.aurora.ui.theme.LocalSortifyDark

@Composable
fun LocationsScreen(vm: AppViewModel) {
    val locations by vm.locations.collectAsStateWithLifecycle()
    val selectedId by vm.selectedId.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()
    var removeTarget by remember { mutableStateOf<WatchedLocationEntity?>(null) }
    var showPathPicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { MutedText(stringResource(R.string.locations_intro)) }
        item {
            GradientButton(
                text = stringResource(R.string.add_path_location),
                onClick = { showPathPicker = true },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MutedText(stringResource(R.string.picker_help))
                MutedText(stringResource(R.string.picker_restricted))
            }
        }

        if (selectedId != null) {
            item { ScanPanel(scan = scan, onScan = vm::scanSelected, onCancel = vm::cancelScan) }
        }
        selectedId?.let { id ->
            item { ScanOptionsPanel(locationId = id) }
        }

        item { Title(stringResource(R.string.saved_locations)) }
        if (locations.isEmpty()) {
            item { MutedText(stringResource(R.string.no_locations)) }
        }
        items(locations, key = { it.id }) { location ->
            LocationCard(
                location = location,
                selected = location.id == selectedId,
                onClick = { vm.select(location.id) },
                onRemove = { removeTarget = location }
            )
        }

    }

    if (showPathPicker) {
        PathPickerDialog(
            onPick = { path ->
                vm.addPathLocation(path)
                showPathPicker = false
            },
            onDismiss = { showPathPicker = false }
        )
    }

    removeTarget?.let { target ->
        AlertDialog(
            containerColor = glassDialogColor(),
            onDismissRequest = { removeTarget = null },
            title = { DialogBlurBehind(); Text(stringResource(R.string.remove_location_title)) },
            text = {
                MutedText(
                    stringResource(R.string.remove_location_body, target.displayPath)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.removeLocation(target.id)
                    removeTarget = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { removeTarget = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun LocationCard(
    location: WatchedLocationEntity,
    selected: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(MaterialTheme.shapes.medium, LocalSortifyDark.current)
            .then(
                if (selected) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(location.displayPath, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                MutedText(stringResource(R.string.group_stat, location.lastFileCount, location.lastTotalBytes.toReadableSize()))
                MutedText(stringResource(R.string.last_scanned, location.lastScanAt.toDateTime()))
            }
            CircleIconButton(SortifyIcons.Delete, label = stringResource(R.string.remove_from_list), onClick = onRemove)
        }
    }
}

@Composable
private fun ScanPanel(scan: ScanUi, onScan: () -> Unit, onCancel: () -> Unit) {
    Panel {
        Title(stringResource(R.string.scanning_title))
        if (scan.scanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            val p = scan.progress
            MutedText(
                if (p == null) stringResource(R.string.starting_scan)
                else stringResource(R.string.scan_progress_location, p.filesFound, p.foldersVisited, p.currentFolder)
            )
        }
        scan.message?.let { MutedText(it) }
        if (scan.scanning) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel_scan)) }
        }
        GradientButton(
            text = stringResource(R.string.scan_this),
            onClick = onScan,
            enabled = !scan.scanning,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ScanOptionsPanel(locationId: Long) {
    val context = LocalContext.current
    val saved = remember(locationId) { ScanOptionsStore.load(context, locationId) }
    var recursive by remember(locationId) { mutableStateOf(saved.recursive) }
    var excludedText by remember(locationId) { mutableStateOf(saved.excludedFolders.sorted().joinToString(", ")) }
    var includedText by remember(locationId) { mutableStateOf(saved.includedFolders.sorted().joinToString(", ")) }
    var savedNote by remember(locationId) { mutableStateOf(false) }
    Panel {
        Title(stringResource(R.string.scan_options_title))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillChip(
                label = stringResource(R.string.scan_all_subfolders),
                selected = recursive,
                onClick = { recursive = true; savedNote = false }
            )
            PillChip(
                label = stringResource(R.string.scan_root_only),
                selected = !recursive,
                onClick = { recursive = false; savedNote = false }
            )
        }
        OutlinedTextField(
            value = includedText,
            onValueChange = { includedText = it; savedNote = false },
            label = { Text(stringResource(R.string.scan_included_label)) },
            supportingText = { Text(stringResource(R.string.scan_included_hint)) },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = excludedText,
            onValueChange = { excludedText = it; savedNote = false },
            label = { Text(stringResource(R.string.scan_excluded_label)) },
            supportingText = { Text(stringResource(R.string.scan_excluded_hint)) },
            modifier = Modifier.fillMaxWidth()
        )
        GlassButton(
            onClick = {
                ScanOptionsStore.save(
                    context,
                    locationId,
                    ScanOptions(
                        recursive = recursive,
                        excludedFolders = parseExcludedFolders(excludedText),
                        includedFolders = parseExcludedFolders(includedText)
                    )
                )
                savedNote = true
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(stringResource(R.string.scan_options_save)) }
        if (savedNote) MutedText(stringResource(R.string.scan_options_saved))
    }
}
