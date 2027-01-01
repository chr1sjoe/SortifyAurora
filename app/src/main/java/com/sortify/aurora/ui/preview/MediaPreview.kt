package com.sortify.aurora.ui.preview

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.media3.common.MediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerControlView
import androidx.media3.ui.PlayerView
import com.sortify.aurora.R
import com.sortify.aurora.ui.icons.SortifyIcons
import com.sortify.aurora.ui.theme.SortifyBrand
import java.io.File
import androidx.compose.foundation.layout.padding

private fun decodeArtwork(data: ByteArray): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1024) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeByteArray(data, 0, data.size, options)?.asImageBitmap()
}.getOrNull()

@Composable
fun MediaPreview(path: String, isVideo: Boolean) {
    val context = LocalContext.current
    val failed = remember(path) { mutableStateOf(false) }
    var metadata by remember(path) { mutableStateOf(MediaMetadata.EMPTY) }
    val exo = remember(path) {
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    failed.value = true
                }

                override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                    metadata = mediaMetadata
                }
            })
            setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
            prepare()
        }
    }

    DisposableEffect(exo) {
        onDispose { exo.release() }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exo) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) exo.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (failed.value) {
        PreviewMessage(stringResource(R.string.preview_failed))
    } else if (isVideo) {
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply { setPlayer(exo) } },
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val artworkData = metadata.artworkData
            val artwork by produceState<ImageBitmap?>(null, artworkData) {
                value = withContext(Dispatchers.Default) { artworkData?.let(::decodeArtwork) }
            }
            val cover = artwork
            if (cover != null) {
                Image(cover, contentDescription = null, modifier = Modifier.size(200.dp))
            } else {
                Icon(
                    SortifyIcons.Audio,
                    contentDescription = null,
                    tint = SortifyBrand.Cyan,
                    modifier = Modifier.size(56.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                metadata.title?.toString()?.takeIf { it.isNotBlank() } ?: File(path).nameWithoutExtension,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            listOfNotNull(metadata.artist, metadata.albumTitle)
                .map { it.toString() }
                .filter { it.isNotBlank() }
                .forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            Spacer(Modifier.height(16.dp))
            AndroidView(
                factory = { ctx ->
                    PlayerControlView(ctx).apply {
                        setPlayer(exo)
                        setShowTimeoutMs(0)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
