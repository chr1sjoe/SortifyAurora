package com.sortify.aurora.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sortify.aurora.R

val SortifyDisplayFont = FontFamily(
    Font(R.font.plus_jakarta_display_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_display_bold, FontWeight.Bold)
)

val SortifyBodyFont = FontFamily(
    Font(R.font.inter_tight_regular, FontWeight.Normal),
    Font(R.font.inter_tight_medium, FontWeight.Medium),
    Font(R.font.inter_tight_semibold, FontWeight.SemiBold),
    Font(R.font.inter_tight_bold, FontWeight.Bold)
)

val SortifyMonoFont = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium)
)

val SortifyTypography: Typography = run {
    val base = Typography()
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = SortifyDisplayFont),
        displayMedium = base.displayMedium.copy(fontFamily = SortifyDisplayFont),
        displaySmall = TextStyle(
            fontFamily = SortifyDisplayFont, fontWeight = FontWeight.Bold,
            fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.6).sp
        ),
        headlineLarge = base.headlineLarge.copy(fontFamily = SortifyDisplayFont),
        headlineMedium = base.headlineMedium.copy(fontFamily = SortifyDisplayFont),
        headlineSmall = TextStyle(
            fontFamily = SortifyDisplayFont, fontWeight = FontWeight.Bold,
            fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.4).sp
        ),
        titleLarge = base.titleLarge.copy(fontFamily = SortifyDisplayFont),
        titleMedium = TextStyle(
            fontFamily = SortifyBodyFont, fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp, lineHeight = 22.sp
        ),
        titleSmall = TextStyle(
            fontFamily = SortifyBodyFont, fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp, lineHeight = 20.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = SortifyBodyFont, fontWeight = FontWeight.Normal,
            fontSize = 16.sp, lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = SortifyBodyFont, fontWeight = FontWeight.Normal,
            fontSize = 14.sp, lineHeight = 20.sp
        ),
        bodySmall = TextStyle(
            fontFamily = SortifyBodyFont, fontWeight = FontWeight.Normal,
            fontSize = 13.sp, lineHeight = 18.sp
        ),
        labelLarge = base.labelLarge.copy(fontFamily = SortifyBodyFont),
        labelMedium = base.labelMedium.copy(fontFamily = SortifyBodyFont),
        labelSmall = TextStyle(
            fontFamily = SortifyMonoFont, fontWeight = FontWeight.Medium,
            fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.8.sp
        )
    )
}
