package com.cooler.control.ui.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ColorOS 17「流体设计（Living Flow Design）」色彩与凝光材质系统。
 */
@Immutable
data class ColorOsColors(
    val isDark: Boolean,
    val background: Color,
    val surfaceTop: Color,
    val surfaceBottom: Color,
    val surfaceElevated: Color,
    val surfaceTonal: Color,
    val islandSurface: Color,
    val islandActivePill: Color,
    val borderHighlight: Color,
    val borderSubtle: Color,
    val divider: Color,
    val primary: Color,
    val primaryBright: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val iceAccent: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val sliderTrack: Color,
    val sliderTick: Color,
    val touchGlow: Color,
    val shadowColor: Color,
)

@Immutable
data class ColorOsTypography(
    val largeTitle: TextStyle = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp,
    ),
    val pageTitle: TextStyle = TextStyle(
        fontSize = 19.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    val sectionTitle: TextStyle = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
    ),
    val cardTitle: TextStyle = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
    ),
    val body: TextStyle = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    val subtitle: TextStyle = TextStyle(
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal,
    ),
    val caption: TextStyle = TextStyle(
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
    ),
    val metricValue: TextStyle = TextStyle(
        fontSize = 32.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.8).sp,
    ),
    val button: TextStyle = TextStyle(
        fontSize = 14.5.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
    ),
)

@Immutable
data class ColorOsShapes(
    val card: RoundedCornerShape = RoundedCornerShape(24.dp),
    val cardInner: RoundedCornerShape = RoundedCornerShape(18.dp),
    val island: RoundedCornerShape = RoundedCornerShape(32.dp),
    val pill: RoundedCornerShape = RoundedCornerShape(999.dp),
    val badge: RoundedCornerShape = RoundedCornerShape(14.dp),
    val slider: RoundedCornerShape = RoundedCornerShape(22.dp),
)

private val ColorOs17LightColors = ColorOsColors(
    isDark = false,
    background = Color(0xFFF3F6FB),
    surfaceTop = Color(0xF5FFFFFF),
    surfaceBottom = Color(0xDEFAFCFF),
    surfaceElevated = Color(0xFAFFFFFF),
    surfaceTonal = Color(0xFFE9EFF8),
    islandSurface = Color(0xEEFFFFFF),
    islandActivePill = Color(0x181677FF),
    borderHighlight = Color(0xF5FFFFFF),
    borderSubtle = Color(0x28849BC2),
    divider = Color(0x12111827),
    primary = Color(0xFF1677FF),
    primaryBright = Color(0xFF3399FF),
    primarySoft = Color(0x1A1677FF),
    onPrimary = Color(0xFFFFFFFF),
    iceAccent = Color(0xFF00A8E8),
    success = Color(0xFF00B578),
    successSoft = Color(0x1A00B578),
    warning = Color(0xFFFF881A),
    warningSoft = Color(0x1CFF881A),
    danger = Color(0xFFF53F5B),
    dangerSoft = Color(0x1AF53F5B),
    textPrimary = Color(0xFF101623),
    textSecondary = Color(0xFF5A657A),
    textTertiary = Color(0xFF8C97AB),
    sliderTrack = Color(0xFFE5ECF6),
    sliderTick = Color(0x4A637391),
    touchGlow = Color(0x221677FF),
    shadowColor = Color(0x1A214070),
)

private val ColorOs17DarkColors = ColorOsColors(
    isDark = true,
    background = Color(0xFF070A10),
    surfaceTop = Color(0xE0181E2B),
    surfaceBottom = Color(0xEB11151F),
    surfaceElevated = Color(0xF21A2130),
    surfaceTonal = Color(0xFF1F2636),
    islandSurface = Color(0xEC161C29),
    islandActivePill = Color(0x2B3B8DFF),
    borderHighlight = Color(0x2BFFFFFF),
    borderSubtle = Color(0x0FFFFFFF),
    divider = Color(0x14FFFFFF),
    primary = Color(0xFF3B8DFF),
    primaryBright = Color(0xFF4EC2FF),
    primarySoft = Color(0x243B8DFF),
    onPrimary = Color(0xFFFFFFFF),
    iceAccent = Color(0xFF2CC8FF),
    success = Color(0xFF23D196),
    successSoft = Color(0x2223D196),
    warning = Color(0xFFFFA03A),
    warningSoft = Color(0x24FFA03A),
    danger = Color(0xFFFF5470),
    dangerSoft = Color(0x24FF5470),
    textPrimary = Color(0xFFF3F6FC),
    textSecondary = Color(0xFF98A4BA),
    textTertiary = Color(0xFF636F85),
    sliderTrack = Color(0xFF1E2534),
    sliderTick = Color(0x4D94A4C2),
    touchGlow = Color(0x2E5CA8FF),
    shadowColor = Color(0x66000000),
)

val LocalColorOsColors = staticCompositionLocalOf { ColorOs17DarkColors }
val LocalColorOsTypography = staticCompositionLocalOf { ColorOsTypography() }
val LocalColorOsShapes = staticCompositionLocalOf { ColorOsShapes() }

object ColorOs {
    val colors: ColorOsColors
        @Composable get() = LocalColorOsColors.current

    val typography: ColorOsTypography
        @Composable get() = LocalColorOsTypography.current

    val shapes: ColorOsShapes
        @Composable get() = LocalColorOsShapes.current
}

@Composable
fun ColorOsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) ColorOs17DarkColors else ColorOs17LightColors
    CompositionLocalProvider(
        LocalColorOsColors provides colors,
        LocalColorOsTypography provides ColorOsTypography(),
        LocalColorOsShapes provides ColorOsShapes(),
        content = content,
    )
}
