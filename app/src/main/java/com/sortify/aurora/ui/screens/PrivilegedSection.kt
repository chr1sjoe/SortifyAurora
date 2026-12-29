package com.sortify.aurora.ui.screens

import com.sortify.aurora.ui.components.GlassButton
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.Process
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.privileged.PrivilegedAccessProvider
import com.sortify.aurora.privileged.ShizukuState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PrivilegedSection() {
    val access = remember { PrivilegedAccessProvider.create() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var checking by remember { mutableStateOf(false) }
    var rootOk by remember { mutableStateOf<Boolean?>(null) }
    var shizuku by remember { mutableStateOf<ShizukuState?>(null) }
    var diagnosis by remember { mutableStateOf<String?>(null) }
    Panel {
        MutedText(access.describeVariant())
        if (access.supportsRootCheck) {
            GlassButton(primary = true, 
                onClick = {
                    checking = true
                    scope.launch {
                        try {
                            rootOk = withContext(Dispatchers.IO) {
                                runCatching { access.checkRoot() }.getOrDefault(false)
                            }
                        } finally {
                            checking = false
                        }
                    }
                },
                enabled = !checking,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.priv_check)) }
            rootOk?.let { ok ->
                MutedText(stringResource(if (ok) R.string.priv_root_ok else R.string.priv_root_missing))
            }
        }
        if (access.supportsShizuku) {
            GlassButton(primary = true, 
                onClick = {
                    checking = true
                    scope.launch {
                        try {
                            val state = withContext(Dispatchers.IO) {
                                runCatching {
                                    access.shizukuState().also { s ->
                                        if (s == ShizukuState.NO_PERMISSION) access.requestShizukuPermission()
                                    }
                                }.getOrDefault(ShizukuState.NOT_RUNNING)
                            }
                            shizuku = state
                            diagnosis = if (state == ShizukuState.NOT_RUNNING) {
                                withContext(Dispatchers.IO) {
                                    runCatching { access.shizukuDiagnosis(context) }
                                        .getOrElse { e -> e.message ?: "" }
                                }
                            } else {
                                null
                            }
                        } finally {
                            checking = false
                        }
                    }
                },
                enabled = !checking,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text(stringResource(R.string.shizuku_check)) }
            shizuku?.let { state ->
                MutedText(
                    stringResource(
                        when (state) {
                            ShizukuState.UNSUPPORTED -> R.string.shizuku_state_unsupported
                            ShizukuState.NOT_RUNNING -> R.string.shizuku_state_not_running
                            ShizukuState.NO_PERMISSION -> R.string.shizuku_state_no_permission
                            ShizukuState.READY -> R.string.shizuku_state_ready
                        }
                    )
                )
            }
            diagnosis?.takeIf { it.isNotBlank() }?.let { MutedText(it) }
            if (shizuku == ShizukuState.NOT_RUNNING) {
                GlassButton(primary = true, 
                    onClick = { restartApp(context) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.shizuku_restart)) }
            }
        }
    }
}

private fun restartApp(context: Context) {
    runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        Handler(Looper.getMainLooper()).postDelayed({ Process.killProcess(Process.myPid()) }, 400L)
    }
}
