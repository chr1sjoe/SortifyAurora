package com.sortify.aurora.ui.preview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.convert.SevenZipTools
import com.sortify.aurora.ui.icons.SortifyIcons
import com.sortify.aurora.ui.theme.SortifyMonoFont
import com.sortify.aurora.util.toReadableSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val ENTRY_LIMIT = 200

private sealed interface ArchiveState {
    data object Loading : ArchiveState
    data object Failed : ArchiveState
    data class Ready(val entries: List<SevenZipTools.ArchiveEntry>) : ArchiveState
}

@Composable
fun ArchivePreview(path: String) {
    val state by produceState<ArchiveState>(ArchiveState.Loading, path) {
        value = withContext(Dispatchers.IO) {
            runCatching { SevenZipTools.listEntries(File(path), null) }
                .fold(
                    onSuccess = { ArchiveState.Ready(it) },
                    onFailure = { ArchiveState.Failed }
                )
        }
    }
    when (val s = state) {
        ArchiveState.Loading -> PreviewLoading()
        ArchiveState.Failed -> PreviewMessage(stringResource(R.string.preview_archive_failed))
        is ArchiveState.Ready -> ArchiveList(s.entries)
    }
}

@Composable
private fun ArchiveList(entries: List<SevenZipTools.ArchiveEntry>) {
    val shown = entries.take(ENTRY_LIMIT)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp)
    ) {
        items(shown) { entry -> ArchiveRow(entry) }
        if (entries.size > ENTRY_LIMIT) {
            item {
                Text(
                    text = stringResource(R.string.preview_archive_more, entries.size - ENTRY_LIMIT),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ArchiveRow(entry: SevenZipTools.ArchiveEntry) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (entry.isFolder) SortifyIcons.Folder else SortifyIcons.Document,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.path,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!entry.isFolder) {
                Text(
                    text = entry.size.toReadableSize(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = SortifyMonoFont),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
