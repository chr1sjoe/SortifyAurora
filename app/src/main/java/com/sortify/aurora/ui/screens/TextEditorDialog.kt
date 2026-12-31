package com.sortify.aurora.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sortify.aurora.R
import com.sortify.aurora.fs.PathAccess
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.glassDialogColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

private const val MAX_EDIT_BYTES = 512 * 1024

private fun readLimited(input: InputStream): ByteArray? = input.use {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val n = it.read(buffer)
        if (n < 0) break
        out.write(buffer, 0, n)
        if (out.size() > MAX_EDIT_BYTES) return null
    }
    out.toByteArray()
}

private fun decodeText(bytes: ByteArray): String? = runCatching {
    Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
        .decode(ByteBuffer.wrap(bytes)).toString()
}.getOrNull()?.takeIf { '\u0000' !in it }

private fun loadText(path: String): String? =
    runCatching { PathAccess.openStream(path)?.let(::readLimited)?.let(::decodeText) }.getOrNull()

private fun saveNew(path: String, bytes: ByteArray, cacheDir: java.io.File): Boolean {
    if (!PathAccess.createFile(path)) return false
    val ok = PathAccess.write(path, bytes, cacheDir)
    if (!ok) PathAccess.delete(path)
    return ok
}

@Composable
fun NewFileDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = onDismiss,
        title = { DialogBlurBehind(); Text(stringResource(R.string.path_new_file)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.editor_file_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { name.trim().let { onCreate(if ('.' in it) it else "$it.txt") } }
            ) { Text(stringResource(R.string.path_action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun TextEditorDialog(path: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var original by remember(path) { mutableStateOf<String?>(null) }
    var text by remember(path) { mutableStateOf("") }
    var error by remember(path) { mutableStateOf<Int?>(null) }
    var saving by remember(path) { mutableStateOf(false) }
    var confirmDiscard by remember(path) { mutableStateOf(false) }
    var current by remember(path) { mutableStateOf(path) }
    var conflict by remember(path) { mutableStateOf(false) }
    var saveAsName by remember(path) { mutableStateOf<String?>(null) }

    LaunchedEffect(path) {
        val (content, failure) = withContext<Pair<String?, Int?>>(Dispatchers.IO) {
            val stream = PathAccess.openStream(path) ?: return@withContext null to R.string.access_denied
            val decoded = runCatching { readLimited(stream)?.let(::decodeText) }.getOrNull()
            if (decoded == null) null to R.string.editor_not_text else decoded to null
        }
        error = failure
        if (content != null) {
            text = content
            original = content
        }
    }

    val dirty = original != null && text != original
    fun close() {
        if (dirty) confirmDiscard = true else onClose()
    }

    fun save(overwrite: Boolean) {
        saving = true
        val snapshot = text
        val target = current
        val expected = original
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                if (!overwrite && loadText(target) != expected) null
                else PathAccess.write(target, snapshot.toByteArray(), context.cacheDir)
            }
            saving = false
            when (result) {
                null -> conflict = true
                true -> {
                    original = snapshot
                    error = null
                }
                false -> error = R.string.editor_save_failed
            }
        }
    }

    fun saveAs(name: String) {
        saving = true
        val snapshot = text
        val target = current.substringBeforeLast('/') + "/" + name
        scope.launch {
            val ok = withContext(Dispatchers.IO) { saveNew(target, snapshot.toByteArray(), context.cacheDir) }
            saving = false
            if (ok) {
                current = target
                original = snapshot
                error = null
            } else {
                error = R.string.editor_save_as_failed
            }
        }
    }

    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        BackHandler { close() }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { close() }) { Text(stringResource(R.string.cancel)) }
                    Text(
                        current.substringAfterLast('/'),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        enabled = original != null && !saving,
                        onClick = { saveAsName = current.substringAfterLast('/') }
                    ) { Text(stringResource(R.string.editor_save_as)) }
                    TextButton(enabled = dirty && !saving, onClick = { save(overwrite = false) }) {
                        Text(stringResource(R.string.editor_save))
                    }
                }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                if (original != null) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    )
                }
            }
        }
    }

    if (conflict) {
        AlertDialog(
            containerColor = glassDialogColor(),
            onDismissRequest = { conflict = false },
            title = { DialogBlurBehind(); Text(stringResource(R.string.editor_conflict_title)) },
            text = { Text(stringResource(R.string.editor_conflict_body)) },
            confirmButton = {
                TextButton(onClick = {
                    conflict = false
                    saveAsName = current.substringAfterLast('/')
                }) { Text(stringResource(R.string.editor_save_as)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { conflict = false }) { Text(stringResource(R.string.cancel)) }
                    TextButton(onClick = {
                        conflict = false
                        save(overwrite = true)
                    }) { Text(stringResource(R.string.editor_overwrite)) }
                }
            }
        )
    }

    saveAsName?.let { name ->
        val clean = name.trim()
        AlertDialog(
            containerColor = glassDialogColor(),
            onDismissRequest = { saveAsName = null },
            title = { DialogBlurBehind(); Text(stringResource(R.string.editor_save_as)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { saveAsName = it },
                    label = { Text(stringResource(R.string.editor_file_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = clean.isNotEmpty() && '/' !in clean && clean != "." && clean != "..",
                    onClick = {
                        saveAsName = null
                        saveAs(clean)
                    }
                ) { Text(stringResource(R.string.editor_save)) }
            },
            dismissButton = { TextButton(onClick = { saveAsName = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    if (confirmDiscard) {
        AlertDialog(
            containerColor = glassDialogColor(),
            onDismissRequest = { confirmDiscard = false },
            title = { DialogBlurBehind(); Text(stringResource(R.string.editor_discard_title)) },
            confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.editor_discard)) } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
