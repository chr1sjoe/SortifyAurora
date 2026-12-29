package com.sortify.aurora.ui.preview

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.fs.FsEntry
import com.sortify.aurora.ui.components.GradientButton
import com.sortify.aurora.ui.components.glassSurface
import com.sortify.aurora.ui.components.sharedFileBounds
import com.sortify.aurora.ui.theme.LocalSortifyDark
import com.sortify.aurora.ui.theme.MotionTokens
import com.sortify.aurora.ui.theme.SortifyMonoFont
import com.sortify.aurora.util.FileOpener
import com.sortify.aurora.util.toDateTime
import com.sortify.aurora.util.toReadableSize
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

internal sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data object Failed : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
}

@Composable
fun FilePreviewPanel(
    entry: FsEntry,
    visibilityScope: AnimatedVisibilityScope,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val dark = LocalSortifyDark.current
    val kind = remember(entry.path) { previewKindOf(entry.name) }
    val scope = rememberCoroutineScope()

    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val regionPx = with(LocalDensity.current) { maxHeight.toPx() }
        val peekPx = regionPx * 0.6f
        val dragOffset = remember(entry.path) { Animatable(0f) }
        val dragState = rememberDraggableState { delta ->
            scope.launch { dragOffset.snapTo((dragOffset.value + delta).coerceIn(0f, regionPx)) }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(maxHeight * 0.9f)
                .sharedFileBounds(entry.path, visibilityScope)
                .offset { IntOffset(0, (dragOffset.value + regionPx * 0.1f).roundToInt()) }
                .glassSurface(28.dp, dark)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = dragState,
                        onDragStopped = { velocity ->
                            val y = dragOffset.value
                            if (velocity > 1500f || y > regionPx * 0.85f) {
                                onDismiss()
                            } else {
                                val target = if (y < peekPx / 2f) 0f else peekPx
                                dragOffset.animateTo(target, MotionTokens.defaultSpatial<Float>())
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                )
            }

            Text(
                text = entry.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = if (entry.lastModified > 0L) {
                "${entry.size.toReadableSize()} · ${entry.lastModified.toDateTime()}"
            } else {
                entry.size.toReadableSize()
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = SortifyMonoFont),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                when (kind) {
                    PreviewKind.IMAGE -> ImagePreview(entry.path, entry.name)
                    PreviewKind.PDF -> PdfPreview(entry.path)
                    PreviewKind.TEXT -> TextPreview(entry.path)
                    PreviewKind.VIDEO -> MediaPreview(entry.path, isVideo = true)
                    PreviewKind.AUDIO -> MediaPreview(entry.path, isVideo = false)
                    PreviewKind.ARCHIVE -> ArchivePreview(entry.path)
                    PreviewKind.UNSUPPORTED -> PreviewMessage(stringResource(R.string.preview_unsupported))
                }
            }
            Spacer(Modifier.height(12.dp))
            GradientButton(
                text = stringResource(R.string.preview_open_with),
                onClick = { FileOpener.open(context, File(entry.path)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun PreviewLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
internal fun PreviewMessage(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
