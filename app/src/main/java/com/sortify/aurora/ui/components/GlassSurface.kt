package com.sortify.aurora.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sortify.aurora.ui.theme.LocalSortifyDark
import com.sortify.aurora.ui.theme.SortifyBrand

fun Modifier.glass(shape: Shape, dark: Boolean = true, emphasis: Boolean = false, blurred: Boolean = false): Modifier =
    this.clip(shape).drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        val diagonal = Offset(size.width, size.height)
        val rimWidth = 1.dp.toPx()
        if (dark) {
            val tint = when {
                emphasis && blurred -> Color(0x99152238)
                emphasis -> Color(0xB8152238)
                blurred -> Color(0x73111A2B)
                else -> Color(0x9E111A2B)
            }
            drawOutline(outline, color = tint)
            drawOutline(
                outline,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x24FFFFFF), Color(0x05FFFFFF)),
                    start = Offset.Zero,
                    end = diagonal
                )
            )
            drawOutline(
                outline,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x59FFFFFF), Color(0x0FFFFFFF)),
                    start = Offset.Zero,
                    end = diagonal
                ),
                style = Stroke(width = rimWidth)
            )
        } else {
            val tint = when {
                emphasis && blurred -> Color(0xD9FFFFFF)
                emphasis -> Color(0xF5FFFFFF)
                blurred -> Color(0x99FFFFFF)
                else -> Color(0xD9FFFFFF)
            }
            drawOutline(outline, color = tint)
            drawOutline(
                outline,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x1A3B82F6), Color(0x0A3B82F6)),
                    start = Offset.Zero,
                    end = diagonal
                )
            )
            drawOutline(
                outline,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xF2FFFFFF), Color(0x7394A3B8)),
                    start = Offset.Zero,
                    end = diagonal
                ),
                style = Stroke(width = rimWidth)
            )
        }
    }

fun Modifier.glassSurface(radius: Dp = 20.dp, dark: Boolean = true): Modifier =
    frostedGlass(RoundedCornerShape(radius), dark, emphasis = true)

fun Modifier.ambientBlueGlow(): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height
    val radius = maxOf(w, h) * 1.4f
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x2E2563EB), Color.Transparent),
            center = Offset(w * 0.15f, h * 0.5f),
            radius = radius
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x1A38BDF8), Color.Transparent),
            center = Offset(w * 0.85f, h * 0.5f),
            radius = radius
        )
    )
}

@Composable
fun AmbientBackdrop(modifier: Modifier = Modifier) {
    val dark = LocalSortifyDark.current
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val far = maxOf(w, h)
        if (dark) {
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0D1830), SortifyBrand.Obsidian, Color(0xFF060A12)),
                    startY = 0f,
                    endY = h
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(0x402563EB), Color.Transparent),
                    center = Offset(w * 0.10f, h * 0.12f),
                    radius = far * 0.55f
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(0x2A38BDF8), Color.Transparent),
                    center = Offset(w * 0.95f, h * 0.55f),
                    radius = far * 0.45f
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(0x1A93C5FD), Color.Transparent),
                    center = Offset(w * 0.25f, h * 0.92f),
                    radius = far * 0.5f
                )
            )
            val unit = minOf(w, h)
            orb(Offset(w * 0.90f, h * 0.14f), unit * 0.26f, Color(0x662563EB), Color(0x1F38BDF8))
            orb(Offset(w * 0.04f, h * 0.47f), unit * 0.30f, Color(0x3338BDF8), Color(0x0F2563EB))
            orb(Offset(w * 0.84f, h * 0.80f), unit * 0.22f, Color(0x5C3B82F6), Color(0x1493C5FD))
        } else {
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFF8FAFF), Color(0xFFEEF3FB)),
                    startY = 0f,
                    endY = h
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(0x332563EB), Color.Transparent),
                    center = Offset(w * 0.10f, h * 0.12f),
                    radius = far * 0.55f
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(0x2238BDF8), Color.Transparent),
                    center = Offset(w * 0.95f, h * 0.55f),
                    radius = far * 0.45f
                )
            )
            val unit = minOf(w, h)
            orb(Offset(w * 0.90f, h * 0.14f), unit * 0.26f, Color(0x403B82F6), Color(0x1A38BDF8))
            orb(Offset(w * 0.04f, h * 0.47f), unit * 0.30f, Color(0x3338BDF8), Color(0x0F2563EB))
            orb(Offset(w * 0.84f, h * 0.80f), unit * 0.22f, Color(0x333B82F6), Color(0x1493C5FD))
        }
    }
}

private fun DrawScope.orb(center: Offset, radius: Float, from: Color, to: Color) {
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(from, to),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        radius = radius,
        center = center
    )
}
