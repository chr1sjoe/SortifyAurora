package com.sortify.aurora.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

@OptIn(ExperimentalSharedTransitionApi::class)
private val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SortifySharedTransitionHost(content: @Composable () -> Unit) {
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            content()
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedFileBounds(path: String, visibilityScope: AnimatedVisibilityScope): Modifier {
    val scope = LocalSharedTransitionScope.current ?: return this
    return with(scope) {
        this@sharedFileBounds.sharedBounds(
            rememberSharedContentState(key = path),
            visibilityScope
        )
    }
}

fun sharedFallbackEnter(): EnterTransition =
    fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.92f)

fun sharedFallbackExit(): ExitTransition =
    fadeOut(animationSpec = tween(220)) + scaleOut(targetScale = 0.92f)
