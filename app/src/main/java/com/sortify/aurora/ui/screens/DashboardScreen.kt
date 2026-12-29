package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.glassDialogColor
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.LocalDockPadding
import com.sortify.aurora.ui.components.GlassButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sortify.aurora.R
import com.sortify.aurora.data.LocationStats
import com.sortify.aurora.domain.BatchState
import androidx.compose.material3.AlertDialog
import com.sortify.aurora.domain.Category
import com.sortify.aurora.domain.categoryStats
import com.sortify.aurora.ui.AppViewModel
import com.sortify.aurora.ui.Destination
import com.sortify.aurora.ui.components.GradientButton
import com.sortify.aurora.ui.components.ambientBlueGlow
import com.sortify.aurora.ui.components.glass
import com.sortify.aurora.ui.components.frostedGlass
import com.sortify.aurora.ui.icons.SortifyIcons
import com.sortify.aurora.ui.icons.icon
import com.sortify.aurora.ui.label
import com.sortify.aurora.ui.theme.LocalSortifyDark
import com.sortify.aurora.ui.theme.SortifyAccents
import com.sortify.aurora.util.readVolumes
import com.sortify.aurora.util.toDateTime
import com.sortify.aurora.util.toReadableSize
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(vm: AppViewModel, onNavigate: (Destination) -> Unit) {
    val locations by vm.locations.collectAsStateWithLifecycle()
    val selectedId by vm.selectedId.collectAsStateWithLifecycle()
    val scanResult by vm.scanResult.collectAsStateWithLifecycle()
    val cached by vm.cachedStats.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()
    val storage by vm.storage.collectAsStateWithLifecycle()
    val batches by vm.batches.collectAsStateWithLifecycle()
    val allFiles by vm.allFiles.collectAsStateWithLifecycle()

    val selected = locations.firstOrNull { it.id == selectedId }
    val live = remember(scanResult) {
        scanResult?.let { result ->
            LocationStats(
                scannedAt = result.scannedAt,
                fileCount = result.files.size,
                folderCount = result.folderCount,
                totalBytes = result.totalBytes,
                categories = result.files.categoryStats()
            )
        }
    }
    val stats: LocationStats? = live ?: cached
    val categories = stats?.categories?.filter { it.count > 0 }.orEmpty()
    val accuracy = when {
        live != null -> stringResource(R.string.data_accurate)
        cached != null -> stringResource(R.string.data_cache)
        else -> stringResource(R.string.not_scanned)
    }
    val lastUpdated = stats?.scannedAt ?: selected?.lastScanAt
    val fileCount = stats?.fileCount ?: selected?.lastFileCount ?: 0
    val folderCount = stats?.folderCount ?: selected?.lastFolderCount ?: 0
    val recentFiles = scanResult?.files?.sortedByDescending { it.lastModified }?.take(5).orEmpty()
    val recentByGroup: List<List<Pair<String, Long>>> = (0..3).map { group ->
        scanResult?.files
            ?.filter { groupOf(it.category) == group }
            ?.sortedByDescending { it.lastModified }
            ?.take(10)
            ?.map { it.name to it.size }
            .orEmpty()
    }

    val context = LocalContext.current
    val volumes = remember(storage) { readVolumes(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshStorage()
                vm.refreshAllFiles()
                vm.refreshCache()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    PullToRefreshBox(
        isRefreshing = scan.scanning,
        onRefresh = {
            vm.refreshStorage()
            vm.refreshAllFiles()
            vm.scanSelected()
        },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 16.dp + LocalDockPadding.current),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Heading(stringResource(R.string.title_home))
                    MutedText(stringResource(R.string.last_updated, lastUpdated.toDateTime()))
                }
                CircleIconButton(
                    icon = SortifyIcons.Search,
                    label = stringResource(R.string.search_title),
                    onClick = { onNavigate(Destination.SEARCH) }
                )
                CircleIconButton(
                    icon = SortifyIcons.Clock,
                    label = stringResource(R.string.history_title),
                    onClick = { onNavigate(Destination.HISTORY) }
                )
            }
        }

        if (scan.scanning) {
            item {
                Panel {
                    Title(stringResource(R.string.scanning))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    scan.progress?.let { p -> MutedText(stringResource(R.string.scan_progress, p.filesFound, p.foldersVisited)) }
                }
            }
        }

        if (allFiles.revokedNotice) {
            item {
                Panel {
                    Title(stringResource(R.string.revoked_title))
                    MutedText(stringResource(R.string.revoked_body))
                    TextButton(onClick = { vm.dismissRevokedNotice() }) { Text(stringResource(R.string.close)) }
                }
            }
        }

        item {
            val s = storage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(MaterialTheme.shapes.large, LocalSortifyDark.current)
                    .ambientBlueGlow()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionLabel(stringResource(R.string.storage_title))
                    if (s == null) {
                        MutedText(stringResource(R.string.storage_unreadable))
                    } else {
                        val percent = (s.usedFraction * 100).roundToInt()
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                "$percent%",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(8.dp))
                            MutedText(stringResource(R.string.used_small))
                        }
                        SegmentedBar(fraction = s.usedFraction)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile(stringResource(R.string.total), s.totalBytes.toReadableSize(), Modifier.weight(1f))
                            StatTile(stringResource(R.string.used), s.usedBytes.toReadableSize(), Modifier.weight(1f))
                            StatTile(stringResource(R.string.free), s.freeBytes.toReadableSize(), Modifier.weight(1f))
                        }
                        MutedText(stringResource(R.string.storage_source))
                        volumes.drop(1).forEach { v ->
                            MutedText(stringResource(R.string.volume_usage, v.label, v.usedBytes.toReadableSize(), v.totalBytes.toReadableSize()))
                        }
                    }
                }
            }
        }

        item {
            Panel {
                Title(stringResource(R.string.summary_title))
                MutedText(selected?.displayPath ?: stringResource(R.string.summary_empty))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile(stringResource(R.string.label_files), fileCount.toString(), Modifier.weight(1f))
                    MetricTile(stringResource(R.string.label_folders), folderCount.toString(), Modifier.weight(1f))
                }
                MutedText(accuracy)
                if (selected == null) {
                    GradientButton(
                        text = stringResource(R.string.choose_location),
                        onClick = { onNavigate(Destination.LOCATIONS) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    GlassButton(
                        onClick = { vm.scanSelected() },
                        enabled = !scan.scanning,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.scan_this)) }
                }
            }
        }

        item {
            Panel {
                Title(stringResource(R.string.recent_files))
                if (recentFiles.isEmpty()) {
                    MutedText(stringResource(R.string.recent_empty))
                } else {
                    recentFiles.forEach { file ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 44.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBox(file.category, 18.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    file.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MutedText(file.lastModified.toDateTime())
                            }
                        }
                    }
                }
            }
        }

        if (stats != null) {
            item { CategoryGrid(stats = stats, recentByGroup = recentByGroup) }
        }

        item {
            val auto by vm.automation.collectAsStateWithLifecycle()
            val pending by vm.pendingCount.collectAsStateWithLifecycle()
            Panel {
                Title(stringResource(R.string.automation_card))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .background(
                                if (auto.enabled) SortifyAccents.success(LocalSortifyDark.current)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                CircleShape
                            )
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        when {
                            !auto.enabled -> stringResource(R.string.auto_off)
                            auto.autoApply -> stringResource(R.string.auto_auto)
                            else -> stringResource(R.string.auto_review)
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                MutedText(
                    if (auto.enabled) stringResource(R.string.auto_interval, auto.intervalHours)
                    else stringResource(R.string.auto_inactive)
                )
                if (pending > 0) MutedText(stringResource(R.string.auto_pending, pending))
                Title(stringResource(R.string.last_activity))
                val last = batches.firstOrNull()
                if (last == null) {
                    MutedText(stringResource(R.string.no_batches))
                } else {
                    MutedText(
                        stringResource(R.string.batch_line, last.rootName, last.plannedCount, BatchState.valueOf(last.state).label(), last.startedAt.toDateTime())
                    )
                }
                MutedText(stringResource(R.string.batch_total, batches.size))
                TextButton(
                    onClick = { onNavigate(Destination.AUTOMATION) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.open_automation)) }
            }
        }

        item { Title(stringResource(R.string.other_features)) }
        item {
            GroupCard {
                NavRow(
                    title = stringResource(R.string.analysis_title),
                    subtitle = stringResource(R.string.analysis_desc),
                    onClick = { onNavigate(Destination.ANALYSIS) }
                )
                NavRow(
                    title = stringResource(R.string.convert_title),
                    subtitle = stringResource(R.string.convert_desc),
                    onClick = { onNavigate(Destination.CONVERT) }
                )
                NavRow(
                    title = stringResource(R.string.automation_row),
                    subtitle = stringResource(R.string.automation_row_desc),
                    onClick = { onNavigate(Destination.AUTOMATION) }
                )
                NavRow(
                    title = stringResource(R.string.search_title),
                    subtitle = stringResource(R.string.search_desc),
                    onClick = { onNavigate(Destination.SEARCH) }
                )
            }
        }
    }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .glass(MaterialTheme.shapes.medium, LocalSortifyDark.current)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        MutedText(label)
    }
}

private fun groupOf(category: Category): Int = when (category) {
    Category.DOCUMENTS -> 0
    Category.IMAGES -> 1
    Category.VIDEOS -> 2
    else -> 3
}

@Composable
private fun CategoryGrid(stats: LocationStats, recentByGroup: List<List<Pair<String, Long>>>) {
    val groups = listOf(
        Category.DOCUMENTS to R.string.cat_documents,
        Category.IMAGES to R.string.cat_images,
        Category.VIDEOS to R.string.cat_videos,
        Category.OTHERS to R.string.cat_other
    )
    var openGroup by remember { mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        groups.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEachIndexed { col, (category, labelRes) ->
                    val index = row * 2 + col
                    val matching = stats.categories.filter { groupOf(it.category) == index }
                    CategoryTileCard(
                        category = category,
                        labelRes = labelRes,
                        count = matching.sumOf { it.count },
                        bytes = matching.sumOf { it.bytes },
                        newest = recentByGroup.getOrNull(index)?.firstOrNull()?.first,
                        modifier = Modifier.weight(1f),
                        onClick = { openGroup = index }
                    )
                }
            }
        }
    }
    val openIndex = openGroup
    if (openIndex != null) {
        val index = openIndex
        val names = recentByGroup.getOrNull(index).orEmpty()
        AlertDialog(
            containerColor = glassDialogColor(),
            onDismissRequest = { openGroup = null },
            title = { DialogBlurBehind(); Text(stringResource(groups[index].second)) },
            text = {
                if (names.isEmpty()) {
                    MutedText(stringResource(R.string.recent_empty))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        names.forEach { (name, size) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                MutedText(size.toReadableSize())
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { openGroup = null }) { Text(stringResource(R.string.close)) }
            }
        )
    }
}

@Composable
private fun CategoryTileCard(
    category: Category,
    labelRes: Int,
    count: Int,
    bytes: Long,
    newest: String?,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .frostedGlass(MaterialTheme.shapes.medium, LocalSortifyDark.current)
            .springClickable(onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CategoryIconBox(category, 18.dp)
        Text(
            stringResource(labelRes),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        MutedText("$count ${stringResource(R.string.unit_files)} · ${bytes.toReadableSize()}")
        Text(
            newest ?: stringResource(R.string.recent_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
