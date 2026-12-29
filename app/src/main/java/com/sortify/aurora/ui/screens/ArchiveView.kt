package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.GlassButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.convert.SevenZipTools
import com.sortify.aurora.fs.PathAccess
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.util.toReadableSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val ARCHIVE_EXTENSIONS = setOf("7z", "zip", "rar", "tar", "iso")

fun isArchiveName(name: String): Boolean =
    name.substringAfterLast('.', "").lowercase() in ARCHIVE_EXTENSIONS

private fun baseFolder(archive: File): File =
    File(checkNotNull(archive.parentFile), archive.name.substringBeforeLast('.'))

private fun uniqueFolder(archive: File): File {
    val parent = checkNotNull(archive.parentFile)
    val base = archive.name.substringBeforeLast('.')
    var candidate = File(parent, base)
    var n = 2
    while (candidate.exists()) {
        candidate = File(parent, "$base ($n)")
        n++
    }
    return candidate
}

@Composable
fun ColumnScope.ArchiveView(archivePath: String, onBack: () -> Unit, onChanged: () -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember(archivePath) { mutableStateOf("") }
    var entries by remember(archivePath) { mutableStateOf<List<SevenZipTools.ArchiveEntry>?>(null) }
    var status by remember(archivePath) { mutableStateOf<String?>(null) }
    var busy by remember(archivePath) { mutableStateOf(false) }

    fun secret(): String? = if (password.isEmpty()) null else password

    fun lacksAccess(): Boolean {
        if (PathAccess.hasDirectAccess()) return false
        status = AppStrings.get(R.string.path_pick_no_access)
        return true
    }

    fun load() {
        busy = true
        val secretNow = secret()
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching { SevenZipTools.listEntries(File(archivePath), secretNow) }
            }
            loaded.onSuccess {
                entries = it
                status = null
            }.onFailure {
                entries = null
                status = AppStrings.get(R.string.archive_open_failed)
            }
            busy = false
        }
    }

    fun extractAll() {
        if (lacksAccess()) return
        busy = true
        val secretNow = secret()
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val archive = File(archivePath)
                    val dest = uniqueFolder(archive)
                    try {
                        dest.mkdirs()
                        val outcome = SevenZipTools.extractToLocal(archive, dest, secretNow) { false }
                        AppStrings.get(R.string.archive_extracted, outcome.files, dest.path)
                    } catch (e: Exception) {
                        dest.deleteRecursively()
                        throw e
                    }
                }
            }
            status = result.getOrElse { AppStrings.get(R.string.archive_extract_failed) }
            if (result.isSuccess) onChanged()
            busy = false
        }
    }

    fun extractOne(entry: SevenZipTools.ArchiveEntry) {
        if (lacksAccess()) return
        busy = true
        val secretNow = secret()
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val archive = File(archivePath)
                    val dest = baseFolder(archive)
                    val existed = dest.exists()
                    try {
                        dest.mkdirs()
                        val outcome = SevenZipTools.extractEntryToLocal(archive, dest, secretNow, entry.index) { false }
                        AppStrings.get(R.string.archive_extracted, outcome.files, dest.path)
                    } catch (e: Exception) {
                        if (!existed) dest.deleteRecursively()
                        throw e
                    }
                }
            }
            status = result.getOrElse { AppStrings.get(R.string.archive_extract_failed) }
            if (result.isSuccess) onChanged()
            busy = false
        }
    }

    LaunchedEffect(archivePath) { load() }

    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        Text(
            File(archivePath).name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
    OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text(stringResource(R.string.archive_password_label)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth()
    )
    MutedText(stringResource(R.string.archive_encrypted_hint))
    MutedText(stringResource(R.string.archive_engine_warning))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(primary = true, 
            onClick = { load() },
            enabled = !busy,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
        ) { Text(stringResource(R.string.archive_load)) }
        GlassButton(
            onClick = { extractAll() },
            enabled = !busy && entries != null,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
        ) { Text(stringResource(R.string.archive_extract_all)) }
    }
    status?.let { MutedText(it) }

    val list = entries
    when {
        busy && list == null -> MutedText(stringResource(R.string.path_pick_loading))
        list == null -> Unit
        list.isEmpty() -> MutedText(stringResource(R.string.files_empty_folder))
        else -> {
            MutedText(stringResource(R.string.archive_entries_count, list.size))
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(list, key = { it.index }) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                entry.path,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            MutedText(
                                if (entry.isFolder) stringResource(R.string.path_folder_label)
                                else entry.size.toReadableSize()
                            )
                        }
                        if (!entry.isFolder) {
                            TextButton(onClick = { extractOne(entry) }, enabled = !busy) {
                                Text(stringResource(R.string.archive_extract_one))
                            }
                        }
                    }
                }
            }
        }
    }
}
