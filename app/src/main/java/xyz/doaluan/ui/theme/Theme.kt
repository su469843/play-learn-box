package xyz.doaluan.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import xyz.doaluan.data.prefs.StyleFamilies

@Immutable
data class ToolColors(
    val style: String,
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
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color,
    val accentAlt: Color,
)

val ToolColors.isDeepSeek: Boolean get() = style == StyleFamilies.DEEPSEEK

// ---------- OpenAI 风格（极简白 / 墨黑 / 绿） ----------

private val OpenAiLightColors = ToolColors(
    style = StyleFamilies.OPENAI,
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
    heroStart = Color(0xFF0D0D0D),
    heroEnd = Color(0xFF10443A),
    onHero = Color(0xFFFFFFFF),
    accentAlt = Color(0xFF10A37F),
)

private val OpenAiDarkColors = ToolColors(
    style = StyleFamilies.OPENAI,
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
    heroStart = Color(0xFF1A2C27),
    heroEnd = Color(0xFF0E1513),
    onHero = Color(0xFFF2F7F5),
    accentAlt = Color(0xFF19C37D),
)

// ---------- DeepSeek 风格（深蓝品牌色 / 蓝白底 / 大圆角） ----------

private val DeepSeekLightColors = ToolColors(
    style = StyleFamilies.DEEPSEEK,
    bg = Color(0xFFFFFFFF),
    bgSecondary = Color(0xFFF4F6FC),
    bgTertiary = Color(0xFFE9EDF8),
    card = Color(0xFFF8FAFF),
    border = Color(0xFFE4E9F5),
    divider = Color(0xFFEDF0F7),
    textPrimary = Color(0xFF1B1F2A),
    textSecondary = Color(0xFF5C6577),
    textTertiary = Color(0xFF949CAE),
    accent = Color(0xFF4D6BFE),
    accentContainer = Color(0xFFE9EEFF),
    onAccentContainer = Color(0xFF3B57E8),
    primaryBtn = Color(0xFF4D6BFE),
    onPrimaryBtn = Color(0xFFFFFFFF),
    error = Color(0xFFE5484D),
    errorContainer = Color(0xFFFDECEC),
    warning = Color(0xFFB76E00),
    warningContainer = Color(0xFFFDF3E1),
    paper = Color(0xFFFFFFFF),
    ink = Color(0xFF1B1F2A),
    scrim = Color(0x66000000),
    heroStart = Color(0xFF4D6BFE),
    heroEnd = Color(0xFF7B93FF),
    onHero = Color(0xFFFFFFFF),
    accentAlt = Color(0xFF2CC5A8),
)

private val DeepSeekDarkColors = ToolColors(
    style = StyleFamilies.DEEPSEEK,
    bg = Color(0xFF15171C),
    bgSecondary = Color(0xFF1F222B),
    bgTertiary = Color(0xFF2A2E3A),
    card = Color(0xFF1C1F27),
    border = Color(0xFF2D3240),
    divider = Color(0xFF282C37),
    textPrimary = Color(0xFFECEEF5),
    textSecondary = Color(0xFFA7AEBE),
    textTertiary = Color(0xFF7B8396),
    accent = Color(0xFF6E86FF),
    accentContainer = Color(0xFF24305C),
    onAccentContainer = Color(0xFFB4C3FF),
    primaryBtn = Color(0xFF4D6BFE),
    onPrimaryBtn = Color(0xFFFFFFFF),
    error = Color(0xFFFF7B7B),
    errorContainer = Color(0xFF3C2426),
    warning = Color(0xFFF5B95F),
    warningContainer = Color(0xFF3B3122),
    paper = Color(0xFF1A1D24),
    ink = Color(0xFFF2F4FA),
    scrim = Color(0x99000000),
    heroStart = Color(0xFF3E58E0),
    heroEnd = Color(0xFF27346E),
    onHero = Color(0xFFF4F6FF),
    accentAlt = Color(0xFF2CC5A8),
)

val LocalToolColors = staticCompositionLocalOf { OpenAiLightColors }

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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun ToolboxTheme(
    style: String = StyleFamilies.OPENAI,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = when (style) {
        StyleFamilies.OPENAI -> if (darkTheme) OpenAiDarkColors else OpenAiLightColors
        else -> if (darkTheme) DeepSeekDarkColors else DeepSeekLightColors
    }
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
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            view.context.findActivity()?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    CompositionLocalProvider(LocalToolColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = ToolTypography, content = content)
    }
}
