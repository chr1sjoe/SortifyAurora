package com.sortify.aurora.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sortify.aurora.ui.screens.springClickable
import com.sortify.aurora.ui.theme.LocalSortifyDark
import com.sortify.aurora.ui.theme.SortifyBrand
import com.sortify.aurora.ui.theme.SortifyEasing
import com.sortify.aurora.ui.theme.rememberReduceMotion

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = LocalSortifyDark.current
    Column(
        modifier = modifier
            .frostedGlass(shape, dark)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val dark = LocalSortifyDark.current
    val shape = RoundedCornerShape(percent = 50)
    val colors = if (dark) SortifyBrand.CtaDark else SortifyBrand.CtaLight
    val content = if (dark) Color(0xFF0B1220) else Color.White
    val pressable = if (enabled) Modifier.springClickable(onClick) else Modifier
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .shadow(
                elevation = if (dark) 10.dp else 6.dp,
                shape = shape,
                spotColor = SortifyBrand.Cyan.copy(alpha = if (dark) 0.45f else 0.25f)
            )
            .clip(shape)
            .background(Brush.linearGradient(colors), shape)
            .border(1.dp, Brush.verticalGradient(listOf(Color(0x99FFFFFF), Color(0x00FFFFFF))), shape)
            .then(pressable)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = content,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val dark = LocalSortifyDark.current
    val shape = RoundedCornerShape(percent = 50)
    val pressable = if (enabled) Modifier.springClickable(onClick) else Modifier
    val tint = if (primary) {
        if (dark) Color(0x3D2563EB) else Color(0x292563EB)
    } else {
        Color.Transparent
    }
    val rim = if (primary) Color(0x8093C5FD) else Color.Transparent
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .glass(shape, dark)
            .background(tint, shape)
            .border(1.dp, rim, shape)
            .then(pressable)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        content = content
    )
}

@Composable
fun PillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val dark = LocalSortifyDark.current
    val shape = RoundedCornerShape(percent = 50)
    val container by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (dark) 0.22f else 0.14f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(200, easing = SortifyEasing),
        label = "chip-bg"
    )
    val edge by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.75f) else Color.Transparent,
        animationSpec = tween(200, easing = SortifyEasing),
        label = "chip-edge"
    )
    val content = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .height(36.dp)
            .glass(shape, dark)
            .background(container, shape)
            .border(1.dp, edge, shape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text = label, color = content, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

val LocalDockPadding = compositionLocalOf { 0.dp }

data class DockItem(val labelRes: Int, val icon: ImageVector)

@Composable
fun FloatingDock(
    items: List<DockItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    blur: BlurContent? = null
) {
    val haptic = LocalHapticFeedback.current
    val dark = LocalSortifyDark.current
    val reduce = rememberReduceMotion()
    val density = LocalDensity.current
    val capsule = RoundedCornerShape(percent = 50)
    val slots = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val slot = slots[selectedIndex]
    val pillX by animateFloatAsState(
        targetValue = slot?.first ?: 0f,
        animationSpec = dockSpec(reduce),
        label = "dock-x"
    )
    val pillW by animateFloatAsState(
        targetValue = slot?.second ?: 0f,
        animationSpec = dockSpec(reduce),
        label = "dock-w"
    )
    val pillFill = if (dark) Color(0x2EBFDBFE) else Color(0x1F1D4ED8)
    val pillRim = if (dark) Color(0x47BFDBFE) else Color(0x331D4ED8)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .height(64.dp)
            .frostedDock(capsule, dark, blur)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(with(density) { pillW.toDp() })
                .graphicsLayer { translationX = pillX }
                .clip(capsule)
                .background(pillFill, capsule)
                .border(1.dp, pillRim, capsule)
        )
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val active = index == selectedIndex
                val tint by animateColorAsState(
                    targetValue = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 200, easing = SortifyEasing),
                    label = "dock-tint"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .onGloballyPositioned { coords ->
                            slots[index] = coords.positionInParent().x to coords.size.width.toFloat()
                        }
                        .clip(CircleShape)
                        .clip(capsule)
                        .clickable {
                            if (!active) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        item.icon,
                        contentDescription = stringResource(item.labelRes),
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

private fun dockSpec(reduce: Boolean): FiniteAnimationSpec<Float> =
    if (reduce) snap<Float>() else spring(dampingRatio = 0.8f, stiffness = 520f)
