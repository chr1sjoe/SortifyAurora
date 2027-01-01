package com.sortify.aurora.external

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.sortify.aurora.R
import com.sortify.aurora.engine.AppLog
import com.sortify.aurora.engine.SafeFiles
import com.sortify.aurora.engine.UniqueName
import com.sortify.aurora.fs.PathAccess
import com.sortify.aurora.ui.screens.PathPickerDialog
import com.sortify.aurora.ui.theme.SortifyTheme
import com.sortify.aurora.ui.theme.ThemeMode
import com.sortify.aurora.util.AppLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ImportActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uris = incoming().filter {
            it.scheme == "content" && it.authority?.substringAfter('@') != "$packageName.fileprovider"
        }
        if (uris.isEmpty() || !PathAccess.hasDirectAccess()) {
            done(getString(if (uris.isEmpty()) R.string.import_nothing else R.string.import_need_access))
            return
        }
        val mode = runCatching {
            ThemeMode.valueOf(getSharedPreferences("settings", MODE_PRIVATE).getString("theme_mode", null)!!)
        }.getOrDefault(ThemeMode.DARK)
        var saving by mutableStateOf(false)
        setContent {
            SortifyTheme(mode) {
                if (saving) CircularProgressIndicator()
                else PathPickerDialog(
                    onPick = { dest ->
                        saving = true
                        lifecycleScope.launch {
                            val saved = withContext(Dispatchers.IO) { uris.count { save(it, File(dest)) } }
                            done(getString(R.string.import_result, saved, uris.size))
                        }
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    @Suppress("DEPRECATION")
    private fun incoming(): List<Uri> = when (intent.action) {
        Intent.ACTION_SEND -> listOfNotNull(intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        Intent.ACTION_SEND_MULTIPLE -> intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        else -> emptyList()
    }

    private fun save(uri: Uri, dir: File): Boolean = runCatching {
        val name = SafeFiles.sanitize(
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            } ?: uri.lastPathSegment
        )
        val input = contentResolver.openInputStream(uri)!!
        val ok = if (!PathAccess.isPrivilegedFolder(dir.path)) SafeFiles.store(input, dir, name) != null
        else saveRestricted(input, dir, name)
        AppLog.result("import $name -> ${dir.path}", ok)
        ok
    }.getOrElse {
        AppLog.error("import failed", it)
        false
    }

    private fun saveRestricted(input: java.io.InputStream, dir: File, name: String): Boolean {
        val staged = File.createTempFile("import", ".tmp", cacheDir)
        return try {
            input.use { source -> staged.outputStream().use { source.copyTo(it) } }
            val taken = PathAccess.list(dir.path)?.map { it.name }?.toSet() ?: return false
            val target = "${dir.path}/${UniqueName.of(name, false, taken)}"
            if (!PathAccess.createFile(target)) return false
            PathAccess.replaceFromFile(target, staged).also { if (!it) PathAccess.delete(target) }
        } finally {
            staged.delete()
        }
    }

    private fun done(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        finish()
    }
}
