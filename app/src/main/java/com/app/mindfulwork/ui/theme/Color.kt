package com.app.mindfulwork.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Vercel Geist design tokens.
 * Light: vercel.com/geist/colors + official gray scale.
 * Dark: Geist Android XML gist (dark surfaces / gray-400–1000).
 */
object GeistLight {
    val background100 = Color(0xFFFFFFFF)
    val background200 = Color(0xFFFAFAFA)
    val gray100 = Color(0xFFF2F2F2)
    val gray200 = Color(0xFFEBEBEB)
    val gray300 = Color(0xFFE6E6E6)
    val gray400 = Color(0xFFEAEAEA)
    val gray500 = Color(0xFFC9C9C9)
    val gray600 = Color(0xFFA8A8A8)
    val gray700 = Color(0xFF8F8F8F)
    val gray800 = Color(0xFF7D7D7D)
    val gray900 = Color(0xFF4D4D4D)
    val gray1000 = Color(0xFF171717)
    val blue700 = Color(0xFF006BFF)
    val red700 = Color(0xFFE5484D)
    val amber700 = Color(0xFFFFB224)
    val green700 = Color(0xFF46A758)
}

object GeistDark {
    val background100 = Color(0xFF0A0A0A)
    val background200 = Color(0xFF000000)
    val gray100 = Color(0xFF1A1A1A)
    val gray200 = Color(0xFF1F1F1F)
    val gray300 = Color(0xFF292929)
    val gray400 = Color(0xFF2E2E2E)
    val gray500 = Color(0xFF454545)
    val gray600 = Color(0xFF878787)
    val gray700 = Color(0xFF8F8F8F)
    val gray800 = Color(0xFF7D7D7D)
    val gray900 = Color(0xFFA1A1A1)
    val gray1000 = Color(0xFFEDEDED)
    val blue700 = Color(0xFF0072F5)
    val red700 = Color(0xFFE5484D)
    val amber700 = Color(0xFFFFB224)
    val green700 = Color(0xFF45A557)
}

data class GeistColors(
    val background: Color,
    val backgroundMuted: Color,
    val surface: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val invertedBackground: Color,
    val invertedText: Color,
    val invertedMuted: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val accent: Color,
    val chartFill: Color,
    val toggleOff: Color
)

fun blendGeist(from: GeistColors, to: GeistColors, fraction: Float): GeistColors {
    val t = fraction.coerceIn(0f, 1f)
    if (t <= 0f) return from
    if (t >= 1f) return to
    return GeistColors(
        background = lerp(from.background, to.background, t),
        backgroundMuted = lerp(from.backgroundMuted, to.backgroundMuted, t),
        surface = lerp(from.surface, to.surface, t),
        border = lerp(from.border, to.border, t),
        textPrimary = lerp(from.textPrimary, to.textPrimary, t),
        textSecondary = lerp(from.textSecondary, to.textSecondary, t),
        textMuted = lerp(from.textMuted, to.textMuted, t),
        invertedBackground = lerp(from.invertedBackground, to.invertedBackground, t),
        invertedText = lerp(from.invertedText, to.invertedText, t),
        invertedMuted = lerp(from.invertedMuted, to.invertedMuted, t),
        success = lerp(from.success, to.success, t),
        warning = lerp(from.warning, to.warning, t),
        error = lerp(from.error, to.error, t),
        accent = lerp(from.accent, to.accent, t),
        chartFill = lerp(from.chartFill, to.chartFill, t),
        toggleOff = lerp(from.toggleOff, to.toggleOff, t)
    )
}

fun geistColors(dark: Boolean): GeistColors {
    return if (dark) {
        GeistColors(
            background = GeistDark.background100,
            backgroundMuted = GeistDark.background200,
            surface = GeistDark.gray100,
            border = GeistDark.gray400,
            textPrimary = GeistDark.gray1000,
            textSecondary = GeistDark.gray900,
            textMuted = GeistDark.gray700,
            invertedBackground = GeistDark.gray1000,
            invertedText = GeistDark.background100,
            invertedMuted = GeistDark.gray500,
            success = GeistDark.green700,
            warning = GeistDark.amber700,
            error = GeistDark.red700,
            accent = GeistDark.blue700,
            chartFill = GeistDark.gray200,
            toggleOff = GeistDark.gray400
        )
    } else {
        GeistColors(
            background = GeistLight.background100,
            backgroundMuted = GeistLight.background200,
            surface = GeistLight.gray100,
            border = GeistLight.gray400,
            textPrimary = GeistLight.gray1000,
            textSecondary = GeistLight.gray900,
            textMuted = GeistLight.gray700,
            invertedBackground = GeistLight.gray1000,
            invertedText = GeistLight.background100,
            invertedMuted = GeistLight.gray600,
            success = GeistLight.green700,
            warning = GeistLight.amber700,
            error = GeistLight.red700,
            accent = GeistLight.blue700,
            chartFill = GeistLight.gray100,
            toggleOff = GeistLight.gray400
        )
    }
}
