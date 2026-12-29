package com.sortify.aurora.ui.screens

import androidx.compose.ui.unit.Dp
import com.sortify.aurora.domain.Category
import com.sortify.aurora.ui.components.glassDialogColor
import com.sortify.aurora.ui.components.DialogBlurBehind
import com.sortify.aurora.ui.components.GlassButton
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sortify.aurora.R
import com.sortify.aurora.domain.CategoryStat
import com.sortify.aurora.domain.ScannedFile
import com.sortify.aurora.ui.categoryColor
import com.sortify.aurora.ui.label
import com.sortify.aurora.ui.theme.LocalSortifyDark
import com.sortify.aurora.ui.components.glass
import com.sortify.aurora.ui.components.frostedGlass
import com.sortify.aurora.ui.theme.SortifyEasing
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.util.toDateTime
import com.sortify.aurora.util.toReadableSize
import androidx.compose.material3.Icon
import com.sortify.aurora.ui.icons.icon
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
private fun rememberAppear(): Animatable<Float, AnimationVector1D> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 260, easing = SortifyEasing))
    }
    return progress
}

private fun Modifier.appearMotion(progress: Animatable<Float, AnimationVector1D>): Modifier =
    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 10.dp.toPx()
    }

fun Modifier.springClickable(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = tween(durationMillis = 160, easing = SortifyEasing),
        label = "press"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick)
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val appear = rememberAppear()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .appearMotion(appear)
            .frostedGlass(MaterialTheme.shapes.medium, LocalSortifyDark.current)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
fun GroupCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val appear = rememberAppear()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .appearMotion(appear)
            .frostedGlass(MaterialTheme.shapes.medium, LocalSortifyDark.current),
        content = content
    )
}

@Composable
fun Heading(text: String) {
    val appear = rememberAppear()
    Column(modifier = Modifier.appearMotion(appear)) {
        Text(
            text,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
fun SegmentedBar(fraction: Float, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360, easing = SortifyEasing),
        label = "segmented-bar"
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(animated)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .glass(RoundedCornerShape(14.dp), LocalSortifyDark.current)
            .padding(12.dp)
    ) {
        SectionLabel(label)
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun Title(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
}

@Composable
fun MutedText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

@Composable
fun NavRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .springClickable(onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            MutedText(subtitle)
        }
        Text("›", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun CompositionBar(stats: List<CategoryStat>) {
    val total = stats.sumOf { it.count }.toFloat()
    val description = stats.joinToString(", ") {
        "${it.category.label()} ${AppStrings.get(R.string.count_files, it.count)}"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(7.dp))
            .semantics { contentDescription = description }
    ) {
        stats.forEach { stat ->
            Box(
                Modifier
                    .weight(stat.count / total)
                    .fillMaxHeight()
                    .background(stat.category.categoryColor())
            )
        }
    }
}

@Composable
fun LegendRow(stat: CategoryStat) {
    Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(stat.category.categoryColor(), CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(stat.category.label(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        MutedText("${AppStrings.get(R.string.count_files, stat.count)} · ${stat.bytes.toReadableSize()}")
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Panel {
        Title(title)
        MutedText(message)
        if (actionLabel != null && onAction != null) {
            GlassButton(primary = true, onClick = onAction, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun FileRow(file: ScannedFile, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .springClickable(onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconBox(file.category, 20.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                file.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MutedText(
                "${file.category.label()} · ${file.size.toReadableSize()} · " +
                    file.relativeDir.ifEmpty { AppStrings.get(R.string.root_label) }
            )
        }
    }
}

@Composable
fun FileDetailDialog(file: ScannedFile, onDismiss: () -> Unit) {
    AlertDialog(
        containerColor = glassDialogColor(),
        onDismissRequest = onDismiss,
        title = { DialogBlurBehind(); Text(file.name, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailLine(AppStrings.get(R.string.detail_category), file.category.label())
                DetailLine(AppStrings.get(R.string.word_size), file.size.toReadableSize())
                DetailLine(
                    AppStrings.get(R.string.detail_folder),
                    file.relativeDir.ifEmpty { AppStrings.get(R.string.root_label) }
                )
                DetailLine(AppStrings.get(R.string.id_mime), file.mime.ifBlank { AppStrings.get(R.string.unknown_label) })
                DetailLine(AppStrings.get(R.string.detail_method), file.method.label())
                DetailLine(AppStrings.get(R.string.detail_modified), file.lastModified.toDateTime())
                DetailLine(
                    AppStrings.get(R.string.detail_movable),
                    if (file.canMove) AppStrings.get(R.string.detail_yes) else AppStrings.get(R.string.detail_protected)
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(AppStrings.get(R.string.close)) } }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column {
        MutedText(label)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun StepHeader(number: Int, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                number.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
        Title(title)
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .springClickable(onClick)
                .semantics { contentDescription = label }
                .glass(CircleShape, LocalSortifyDark.current),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun CategoryIconBox(category: Category, iconSize: Dp) {
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(category.categoryColor().copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            category.icon(),
            contentDescription = null,
            tint = category.categoryColor(),
            modifier = Modifier.size(iconSize)
        )
    }
}
