package com.sortify.aurora.external

import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.sortify.aurora.R
import com.sortify.aurora.engine.SafeFiles
import com.sortify.aurora.fs.PathAccess
import com.sortify.aurora.ui.components.glassDialogColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

object ExternalEdit {
    private const val PREFS = "external_edit"
    private const val DIRECT_LIMIT = 32L * 1024 * 1024

    class Session(val path: String, val copy: File, val baseline: String)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun pending(context: Context): Session? {
        val store = prefs(context)
        val path = store.getString("path", null) ?: return null
        val copy = File(store.getString("copy", null) ?: return null)
        return if (copy.isFile) Session(path, copy, store.getString("baseline", "").orEmpty()) else null
    }

    fun changed(session: Session): Boolean =
        runCatching { SafeFiles.fingerprint(session.copy.inputStream()) != session.baseline }.getOrDefault(false)

    fun originalChanged(session: Session): Boolean = runCatching {
        SafeFiles.fingerprint(PathAccess.openStream(session.path)!!) != session.baseline
    }.getOrDefault(true)

    fun prepare(context: Context, path: String): Session? = runCatching {
        val dir = File(context.cacheDir, "edit").apply { deleteRecursively(); mkdirs() }
        val copy = File(dir, SafeFiles.sanitize(path.substringAfterLast('/')))
        PathAccess.openStream(path)!!.use { input -> copy.outputStream().use { input.copyTo(it) } }
        val baseline = SafeFiles.fingerprint(copy.inputStream())
        prefs(context).edit().putString("path", path).putString("copy", copy.path).putString("baseline", baseline).commit()
        Session(path, copy, baseline)
    }.getOrNull()

    fun open(context: Context, session: Session): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", session.copy)
        val type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(session.copy.extension.lowercase()) ?: "*/*"
        val intent = Intent(Intent.ACTION_EDIT)
            .setDataAndType(uri, type)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        intent.clipData = android.content.ClipData.newRawUri("", uri)
        if (context.packageManager.resolveActivity(intent, 0) == null) return@runCatching false
        context.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    fun save(context: Context, session: Session): Boolean = runCatching {
        val direct = PathAccess.hasDirectAccess() && !PathAccess.isPrivilegedFolder(session.path)
        val ok = if (direct) SafeFiles.overwrite(session.copy, File(session.path))
        else session.copy.length() <= DIRECT_LIMIT &&
            PathAccess.write(session.path, session.copy.readBytes(), context.cacheDir)
        if (ok) clear(context)
        ok
    }.getOrDefault(false)

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
        File(context.cacheDir, "edit").deleteRecursively()
    }
}

@Composable
fun EditReturnDialog() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var session by remember { mutableStateOf<ExternalEdit.Session?>(null) }
    var conflict by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    val found = withContext(Dispatchers.IO) {
                        ExternalEdit.pending(context)?.takeIf(ExternalEdit::changed)
                            ?.let { it to ExternalEdit.originalChanged(it) }
                    }
                    session = found?.first
                    conflict = found?.second == true
                    failed = false
                }
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val current = session ?: return
    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = { session = null },
        title = { Text(stringResource(R.string.edit_save_title)) },
        text = {
            val body = stringResource(
                if (failed) R.string.edit_save_failed
                else if (conflict) R.string.edit_save_conflict
                else R.string.edit_save_body
            )
            Text(current.path.substringAfterLast('/') + "\n\n" + body)
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { ExternalEdit.save(context, current) }
                    if (ok) session = null else failed = true
                }
            }) { Text(stringResource(if (conflict) R.string.op_replace else R.string.editor_save)) }
        },
        dismissButton = {
            TextButton(onClick = {
                ExternalEdit.clear(context)
                session = null
            }) { Text(stringResource(R.string.edit_discard)) }
        }
    )
}
