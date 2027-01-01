package com.sortify.aurora.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sortify.aurora.R
import com.sortify.aurora.engine.AppLog
import kotlinx.coroutines.delay

@Composable
fun LogDialog(onDismiss: () -> Unit) {
    var lines by remember { mutableStateOf(AppLog.lines()) }
    val state = rememberLazyListState()
    LaunchedEffect(Unit) {
        while (true) {
            val next = AppLog.lines()
            if (next != lines) lines = next
            delay(1000)
        }
    }
    LaunchedEffect(lines) {
        if (lines.isNotEmpty()) state.scrollToItem(lines.lastIndex)
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFF05070A)).safeDrawingPadding().padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.log_title), color = Color.White)
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.float_close)) }
            }
            Text(AppLog.path, color = Color(0xFF94A3B8), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            LazyColumn(state = state, modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(lines) { line ->
                    Text(
                        line,
                        color = if (line.contains(" E ")) Color(0xFFFCA5A5) else Color(0xFF86EFAC),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
