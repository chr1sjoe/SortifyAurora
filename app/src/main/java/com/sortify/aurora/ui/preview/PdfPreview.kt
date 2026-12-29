package com.sortify.aurora.ui.preview

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private const val PAGE_WIDTH_PX = 1080

private class PdfDocument(
    private val descriptor: ParcelFileDescriptor,
    private val renderer: PdfRenderer
) {
    val pageCount: Int = renderer.pageCount
    private val lock = Mutex()

    suspend fun renderPage(index: Int, targetWidth: Int): Bitmap = lock.withLock {
        renderer.openPage(index).use { page ->
            val height = (targetWidth * page.height / page.width.toFloat()).toInt().coerceAtLeast(1)
            Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888).apply {
                eraseColor(android.graphics.Color.WHITE)
                page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        }
    }

    fun close() {
        renderer.close()
        descriptor.close()
    }
}

@Composable
fun PdfPreview(path: String) {
    val state by produceState<LoadState<PdfDocument>>(LoadState.Loading, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val descriptor = ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY)
                try {
                    PdfDocument(descriptor, PdfRenderer(descriptor))
                } catch (e: Exception) {
                    descriptor.close()
                    throw e
                }
            }.getOrNull()
        }?.let { LoadState.Ready(it) } ?: LoadState.Failed
    }

    val opened = (state as? LoadState.Ready)?.value
    DisposableEffect(opened) {
        onDispose { opened?.close() }
    }

    when (val s = state) {
        LoadState.Loading -> PreviewLoading()
        LoadState.Failed -> PreviewMessage(stringResource(R.string.preview_failed))
        is LoadState.Ready -> PdfPages(s.value)
    }
}

@Composable
private fun PdfPages(document: PdfDocument) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(document.pageCount) { index -> PdfPageImage(document, index) }
    }
}

@Composable
private fun PdfPageImage(document: PdfDocument, index: Int) {
    val bitmap by produceState<ImageBitmap?>(null, document, index) {
        value = withContext(Dispatchers.IO) {
            runCatching { document.renderPage(index, PAGE_WIDTH_PX) }.getOrNull()?.asImageBitmap()
        }
    }
    val loaded = bitmap
    if (loaded == null) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.707f))
    } else {
        Image(
            bitmap = loaded,
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
