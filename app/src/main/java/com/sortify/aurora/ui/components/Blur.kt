package com.sortify.aurora.ui.components

import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import java.util.function.Consumer

private val BackdropBlurRadius = 24.dp
private val DialogBlurRadius = 20.dp

class BlurredBackdrop internal constructor(
    internal val layer: GraphicsLayer,
    internal val host: View
) {
    internal var origin by mutableStateOf(Offset.Zero)
    internal var version by mutableIntStateOf(0)

    fun invalidate() {
        version++
    }
}

class BlurContent internal constructor(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)
    internal var version by mutableIntStateOf(0)

    fun invalidate() {
        version++
    }
}

val LocalBlurredBackdrop = staticCompositionLocalOf<BlurredBackdrop?> { null }

@Composable
fun rememberBlurredBackdrop(): BlurredBackdrop? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val layer = rememberGraphicsLayer()
    val view = LocalView.current
    return remember(layer, view) { BlurredBackdrop(layer, view) }
}

@Composable
fun rememberBlurContent(): BlurContent? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val layer = rememberGraphicsLayer()
    return remember(layer) { BlurContent(layer) }
}

fun Modifier.blurredBackdropSource(backdrop: BlurredBackdrop?): Modifier =
    if (backdrop == null) {
        this
    } else {
        this
            .onGloballyPositioned { backdrop.origin = it.positionInRoot() }
            .drawWithContent {
                val radius = BackdropBlurRadius.toPx()
                backdrop.layer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                if (backdrop.version >= 0) {
                    backdrop.layer.record { this@drawWithContent.drawContent() }
                }
                drawContent()
            }
    }

fun Modifier.blurContentSource(content: BlurContent?): Modifier = composed {
    if (content == null) {
        Modifier
    } else {
        val connection = remember(content) {
            object : NestedScrollConnection {
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (consumed != Offset.Zero) content.invalidate()
                    return Offset.Zero
                }
            }
        }
        Modifier
            .nestedScroll(connection)
            .onGloballyPositioned { content.origin = it.positionInRoot() }
            .drawWithContent {
                content.layer.record { this@drawWithContent.drawContent() }
                drawLayer(content.layer)
            }
    }
}

@Composable
private fun RefreshBackdrop(backdrop: BlurredBackdrop) {
    LaunchedEffect(backdrop) {
        withFrameNanos { }
        backdrop.invalidate()
    }
}

fun Modifier.frostedGlass(shape: Shape, dark: Boolean, emphasis: Boolean = false): Modifier = composed {
    val backdrop = LocalBlurredBackdrop.current
    val view = LocalView.current
    if (backdrop == null || backdrop.host !== view) {
        Modifier.glass(shape, dark, emphasis)
    } else {
        var origin by remember { mutableStateOf(Offset.Zero) }
        RefreshBackdrop(backdrop)
        Modifier
            .clip(shape)
            .onGloballyPositioned { origin = it.positionInRoot() }
            .drawBehind {
                translate(left = backdrop.origin.x - origin.x, top = backdrop.origin.y - origin.y) {
                    drawLayer(backdrop.layer)
                }
            }
            .glass(shape, dark, emphasis, blurred = true)
    }
}

fun Modifier.frostedDock(shape: Shape, dark: Boolean, content: BlurContent?): Modifier = composed {
    val backdrop = LocalBlurredBackdrop.current
    if (backdrop == null || content == null) {
        Modifier.frostedGlass(shape, dark)
    } else {
        val blurLayer = rememberGraphicsLayer()
        RefreshBackdrop(backdrop)
        var origin by remember { mutableStateOf(Offset.Zero) }
        Modifier
            .clip(shape)
            .onGloballyPositioned { origin = it.positionInRoot() }
            .drawBehind {
                translate(left = backdrop.origin.x - origin.x, top = backdrop.origin.y - origin.y) {
                    drawLayer(backdrop.layer)
                }
                if (content.version >= 0) {
                    val radius = BackdropBlurRadius.toPx()
                    blurLayer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                    blurLayer.record {
                        translate(left = content.origin.x - origin.x, top = content.origin.y - origin.y) {
                            drawLayer(content.layer)
                        }
                    }
                    drawLayer(blurLayer)
                }
            }
            .glass(shape, dark, blurred = true)
    }
}

@Composable
private fun windowBlurAvailable(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(WindowManager::class.java) }
    var enabled by remember(manager) { mutableStateOf(manager?.isCrossWindowBlurEnabled == true) }
    DisposableEffect(manager) {
        val listener = Consumer<Boolean> { enabled = it }
        manager?.addCrossWindowBlurEnabledListener(listener)
        onDispose { manager?.removeCrossWindowBlurEnabledListener(listener) }
    }
    return enabled
}

@Composable
fun glassDialogColor(): Color {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    return if (windowBlurAvailable()) base.copy(alpha = 0.82f) else base
}

@Composable
fun DialogBlurBehind() {
    if (!windowBlurAvailable()) return
    val view = LocalView.current
    val radius = with(LocalDensity.current) { DialogBlurRadius.roundToPx() }
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.also { it.setBlurBehindRadius(radius) }
        }
    }
}
