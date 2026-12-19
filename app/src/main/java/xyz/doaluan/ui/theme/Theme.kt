package xyz.doaluan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class ToolColors(
    val bg: Color,
    val bgSecondary: Color,
    val bgTertiary: Color,
    val card: Color,
    val border: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val primaryBtn: Color,
    val onPrimaryBtn: Color,
    val error: Color,
    val errorContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val paper: Color,
    val ink: Color,
    val scrim: Color,
)

private val LightColors = ToolColors(
    bg = Color(0xFFFFFFFF),
    bgSecondary = Color(0xFFF7F7F8),
    bgTertiary = Color(0xFFEFEFF1),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFE5E5E5),
    divider = Color(0xFFECECEF),
    textPrimary = Color(0xFF0D0D0D),
    textSecondary = Color(0xFF6B6B76),
    textTertiary = Color(0xFF9A9AA5),
    accent = Color(0xFF10A37F),
    accentContainer = Color(0xFFE6F4EF),
    onAccentContainer = Color(0xFF0B7A5F),
    primaryBtn = Color(0xFF0D0D0D),
    onPrimaryBtn = Color(0xFFFFFFFF),
    error = Color(0xFFD93025),
    errorContainer = Color(0xFFFCE8E6),
    warning = Color(0xFFB26A00),
    warningContainer = Color(0xFFFDF2E3),
    paper = Color(0xFFFFFFFF),
    ink = Color(0xFF111111),
    scrim = Color(0x66000000),
)

private val DarkColors = ToolColors(
    bg = Color(0xFF212121),
    bgSecondary = Color(0xFF2A2A2A),
    bgTertiary = Color(0xFF333333),
    card = Color(0xFF2A2A2A),
    border = Color(0xFF3A3A3E),
    divider = Color(0xFF343438),
    textPrimary = Color(0xFFECECEC),
    textSecondary = Color(0xFFB4B4BC),
    textTertiary = Color(0xFF8E8E96),
    accent = Color(0xFF19C37D),
    accentContainer = Color(0xFF173B31),
    onAccentContainer = Color(0xFF7FE0BE),
    primaryBtn = Color(0xFFFFFFFF),
    onPrimaryBtn = Color(0xFF0D0D0D),
    error = Color(0xFFF28B82),
    errorContainer = Color(0xFF3C2422),
    warning = Color(0xFFF5B95F),
    warningContainer = Color(0xFF3B3122),
    paper = Color(0xFF1B1B1B),
    ink = Color(0xFFF2F2F2),
    scrim = Color(0x99000000),
)

val LocalToolColors = staticCompositionLocalOf { LightColors }

object ToolTheme {
    val colors: ToolColors
        @Composable
        @ReadOnlyComposable
        get() = LocalToolColors.current
}

private val ToolTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)

@Composable
fun ToolboxTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkColors else LightColors
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            primaryContainer = colors.accentContainer,
            onPrimaryContainer = colors.onAccentContainer,
            secondary = colors.textSecondary,
            onSecondary = colors.bg,
            secondaryContainer = colors.bgTertiary,
            onSecondaryContainer = colors.textPrimary,
            background = colors.bg,
            onBackground = colors.textPrimary,
            surface = colors.bg,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.bgSecondary,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            outlineVariant = colors.divider,
            error = colors.error,
            onError = Color.White,
            surfaceContainer = colors.bgSecondary,
            surfaceContainerHigh = colors.bgSecondary,
            surfaceContainerLow = colors.bgSecondary,
            surfaceContainerHighest = colors.bgTertiary,
            surfaceContainerLowest = colors.bg,
            scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            primaryContainer = colors.accentContainer,
            onPrimaryContainer = colors.onAccentContainer,
            secondary = colors.textSecondary,
            onSecondary = colors.bg,
            secondaryContainer = colors.bgTertiary,
            onSecondaryContainer = colors.textPrimary,
            background = colors.bg,
            onBackground = colors.textPrimary,
            surface = colors.bg,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.bgSecondary,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            outlineVariant = colors.divider,
            error = colors.error,
            onError = Color.White,
            surfaceContainer = colors.bgSecondary,
            surfaceContainerHigh = colors.bgSecondary,
            surfaceContainerLow = colors.bgSecondary,
            surfaceContainerHighest = colors.bgTertiary,
            surfaceContainerLowest = colors.bg,
            scrim = Color.Black,
        )
    }
    CompositionLocalProvider(LocalToolColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = ToolTypography, content = content)
    }
}
