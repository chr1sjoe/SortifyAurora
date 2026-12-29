package com.sortify.aurora.ui.screens

import androidx.compose.ui.draw.clip
import com.sortify.aurora.ui.components.DialogBlurBehind
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sortify.aurora.R
import com.sortify.aurora.fs.FsEntry
import com.sortify.aurora.fs.PathAccess
import com.sortify.aurora.fs.StoragePaths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.ui.graphics.Color
import com.sortify.aurora.ui.components.glass
import com.sortify.aurora.ui.theme.LocalSortifyDark

@Composable
fun PathPickerDialog(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var current by remember { mutableStateOf<String?>(null) }
    var entries by remember { mutableStateOf<List<FsEntry>?>(null) }
    var loading by remember { mutableStateOf(false) }
    val volumes = remember { volumeRoots() }
    LaunchedEffect(current) {
        val path = current
        if (path == null) {
            entries = null
            loading = false
            return@LaunchedEffect
        }
        loading = true
        entries = withContext(Dispatchers.IO) { PathAccess.browse(path) }
        loading = false
    }
    val path = current
    val atVolumeRoot = path?.let { StoragePaths.relativeToVolume(it) == "" } == true
    val folders = entries?.filter { it.isDirectory && !it.name.startsWith('.') } ?: emptyList()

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
                Text(stringResource(R.string.path_pick_title), style = MaterialTheme.typography.titleMedium)
                if (path == null) {
                    Text(
                        stringResource(R.string.path_pick_volumes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        items(volumes) { root ->
                            Text(
                                root,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp)).clickable { current = root }
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { current = if (atVolumeRoot) null else path.substringBeforeLast('/') }) {
                            Text(stringResource(R.string.path_pick_up))
                        }
                        Text(
                            path,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (atVolumeRoot) {
                        Text(
                            stringResource(R.string.path_pick_volume_root),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when {
                            !PathAccess.hasDirectAccess() -> PickerNote(stringResource(R.string.path_pick_no_access))
                            loading -> PickerNote(stringResource(R.string.path_pick_loading))
                            entries == null -> PickerNote(stringResource(R.string.path_pick_unreadable))
                            folders.isEmpty() -> PickerNote(stringResource(R.string.path_pick_empty))
                            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(folders) { folder ->
                                    Text(
                                        folder.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp)).clickable { current = folder.path }
                                            .padding(vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    TextButton(
                        onClick = { path?.let(onPick) },
                        enabled = path != null && !atVolumeRoot
                    ) { Text(stringResource(R.string.path_pick_confirm)) }
                }
            }
        }
    }
}

@Composable
private fun PickerNote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

private fun volumeRoots(): List<String> {
    val roots = ArrayList<String>()
    roots += "/storage/emulated/0"
    File("/storage").listFiles()
        ?.filter { it.isDirectory && it.name != "emulated" && it.name != "self" }
        ?.sortedBy { it.name }
        ?.forEach { roots += it.path }
    return roots
}
