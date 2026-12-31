package com.chessanalyzer.pro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AppColors {
    val Background = Color(0xFF0B1117)
    val Surface = Color(0xFF131C26)
    val SurfaceElevated = Color(0xFF1B2735)
    val Border = Color(0xFF28384A)

    val AccentCyan = Color(0xFF22D3EE)
    val AccentCyanSoft = Color(0xFF0E7490)
    val AccentEmerald = Color(0xFF10B981)
    val AccentAmber = Color(0xFFF59E0B)
    val AccentDanger = Color(0xFFEF4444)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    // Refined tournament emerald-slate chessboard palette for dark UI
    val BoardLightSquare = Color(0xFFDDE5D5)
    val BoardDarkSquare = Color(0xFF4D725B)
    val BoardLastMoveLight = Color(0xFFE7DA7A)
    val BoardLastMoveDark = Color(0xFF9E9C3F)
    val BoardSelected = Color(0xFFF59E0B)
    val BoardCheckGlow = Color(0xFFEF4444)
    val BoardBestArrow = Color(0xFF00E5FF)
    val BoardBestArrowOutline = Color(0xFF062A36)
}

private val DarkColors = darkColorScheme(
    primary = AppColors.AccentCyan,
    onPrimary = Color(0xFF04222A),
    secondary = AppColors.AccentEmerald,
    onSecondary = Color(0xFF032319),
    tertiary = AppColors.AccentAmber,
    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Surface,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.SurfaceElevated,
    onSurfaceVariant = AppColors.TextSecondary,
    outline = AppColors.Border,
    error = AppColors.AccentDanger,
    onError = Color.White
)

private val AppTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        letterSpacing = (-0.2).sp,
        color = AppColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = AppColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = AppColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = AppColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        color = AppColors.TextSecondary
    )
)

@Composable
fun ChessAnalyzerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = AppTypography,
        content = content
    )
}
