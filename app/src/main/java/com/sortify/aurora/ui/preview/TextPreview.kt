package com.sortify.aurora.ui.preview

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.ui.theme.SortifyMonoFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val TEXT_LIMIT_BYTES = 256 * 1024

private class TextContent(val text: String, val truncated: Boolean)

private fun readTextSafely(path: String): TextContent? = runCatching {
    val file = File(path)
    val buffer = ByteArray(TEXT_LIMIT_BYTES)
    val total = file.inputStream().use { input ->
        var read = 0
        while (read < TEXT_LIMIT_BYTES) {
            val n = input.read(buffer, read, TEXT_LIMIT_BYTES - read)
            if (n < 0) break
            read += n
        }
        read
    }
    val slice = buffer.copyOf(total)
    if (slice.contains(0.toByte())) null
    else TextContent(String(slice, Charsets.UTF_8), truncated = file.length() > total)
}.getOrNull()

@Composable
fun TextPreview(path: String) {
    val state by produceState<LoadState<TextContent>>(LoadState.Loading, path) {
        value = withContext(Dispatchers.IO) { readTextSafely(path) }
            ?.let { LoadState.Ready(it) }
            ?: LoadState.Failed
    }
    when (val s = state) {
        LoadState.Loading -> PreviewLoading()
        LoadState.Failed -> PreviewMessage(stringResource(R.string.preview_failed))
        is LoadState.Ready -> TextBody(s.value)
    }
}

@Composable
private fun TextBody(content: TextContent) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        if (content.truncated) {
            Text(
                text = stringResource(R.string.preview_text_truncated),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = content.text,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = SortifyMonoFont),
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = false,
            modifier = Modifier.horizontalScroll(rememberScrollState())
        )
    }
}
