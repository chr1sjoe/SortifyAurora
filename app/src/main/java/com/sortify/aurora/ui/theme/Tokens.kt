package com.sortify.aurora.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object SortifyBrand {
    val Obsidian = Color(0xFF090D16)
    val ElectricBlue = Color(0xFF2563EB)
    val Cyan = Color(0xFF38BDF8)
    val Sky = Color(0xFF7DD3FC)

    val Gradient: List<Color> = listOf(ElectricBlue, Cyan, Sky)

    val CtaDark: List<Color> = listOf(Color(0xFFBFDBFE), Color(0xFF7DD3FC), Color(0xFF38BDF8))

    val CtaLight: List<Color> = listOf(Color(0xFF1E40AF), Color(0xFF1D4ED8), Color(0xFF0369A1))
}

val SortifyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object SortifyMotion {
    fun <T> fastSpatialSpec(): SpringSpec<T> = spring(dampingRatio = 0.6f, stiffness = 1400f)
}
