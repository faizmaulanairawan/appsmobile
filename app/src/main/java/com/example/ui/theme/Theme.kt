package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ThemeMorphEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val THEME_MORPH_MS = 420

enum class SiasnThemeMode(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val isDarkPalette: Boolean
) {
    LIGHT(
        label = "Mode Cerah",
        shortLabel = "Cerah",
        subtitle = "Kristal & safir",
        isDarkPalette = false
    ),
    DARK(
        label = "Mode Gelap",
        shortLabel = "Gelap",
        subtitle = "Karbon OLED",
        isDarkPalette = true
    ),
    AURORA(
        label = "Mode Aurora",
        shortLabel = "Aurora",
        subtitle = "Borealis cyan",
        isDarkPalette = true
    );

    fun next(): SiasnThemeMode = when (this) {
        LIGHT -> DARK
        DARK -> AURORA
        AURORA -> LIGHT
    }

    companion object {
        fun fromStored(raw: String?, systemDark: Boolean): SiasnThemeMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                ?: if (systemDark) DARK else LIGHT
        }
    }
}

@Immutable
data class SiasnExtendedColors(
    val isDark: Boolean,
    val themeMode: SiasnThemeMode,
    val accentPrimary: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val orange: Color,
    val orangeContainer: Color,
    val onOrangeContainer: Color,
    val purple: Color,
    val purpleContainer: Color,
    val onPurpleContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val navyBadgeBg: Color,
    val navyBadgeFg: Color,
    val cardBorder: Color,
    val canvasTop: Color,
    val canvasBottom: Color,
    val topBarStart: Color,
    val topBarMid: Color,
    val topBarEnd: Color,
    val heroGradientStart: Color,
    val heroGradientMid: Color,
    val heroGradientEnd: Color,
    val heroAccent: Color,
    val ambientGlowPrimary: Color,
    val ambientGlowSecondary: Color,
    val shimmerHighlight: Color
)

private val LightExtendedColors = SiasnExtendedColors(
    isDark = false,
    themeMode = SiasnThemeMode.LIGHT,
    accentPrimary = RoyalBlue600,
    info = Sky500,
    infoContainer = Sky100,
    onInfoContainer = Color(0xFF0369A1),
    success = Emerald600,
    successContainer = Emerald100,
    onSuccessContainer = Emerald900,
    warning = Amber600,
    warningContainer = Amber100,
    onWarningContainer = Color(0xFF92400E),
    orange = Orange600,
    orangeContainer = Orange100,
    onOrangeContainer = Color(0xFF9A3412),
    purple = Purple600,
    purpleContainer = Purple100,
    onPurpleContainer = Color(0xFF5B21B6),
    danger = Rose600,
    dangerContainer = Rose100,
    onDangerContainer = Color(0xFF9F1239),
    navyBadgeBg = Color(0xFFDBEAFE),
    navyBadgeFg = Sapphire700,
    cardBorder = PorcelainCardBorder,
    canvasTop = PorcelainCanvasTop,
    canvasBottom = PorcelainCanvasBottom,
    topBarStart = IndigoHeaderStart,
    topBarMid = IndigoHeaderMid,
    topBarEnd = IndigoHeaderEnd,
    heroGradientStart = Sapphire900,
    heroGradientMid = RoyalBlue600,
    heroGradientEnd = Sky500,
    heroAccent = Amber200,
    ambientGlowPrimary = Sky400.copy(alpha = 0.11f),
    ambientGlowSecondary = RoyalBlue600.copy(alpha = 0.07f),
    shimmerHighlight = Color.White.copy(alpha = 0.26f)
)

private val DarkExtendedColors = SiasnExtendedColors(
    isDark = true,
    themeMode = SiasnThemeMode.DARK,
    accentPrimary = IceBlue400,
    info = Sky400,
    infoContainer = Color(0xFF0D2742),
    onInfoContainer = Sky200,
    success = Emerald400,
    successContainer = Color(0xFF0A2E25),
    onSuccessContainer = Emerald200,
    warning = Amber400,
    warningContainer = Color(0xFF332006),
    onWarningContainer = Amber200,
    orange = Orange400,
    orangeContainer = Color(0xFF361708),
    onOrangeContainer = Orange200,
    purple = IceIndigo400,
    purpleContainer = Color(0xFF1F1D45),
    onPurpleContainer = Purple200,
    danger = Rose400,
    dangerContainer = Color(0xFF3B0E1D),
    onDangerContainer = Rose200,
    navyBadgeBg = Color(0xFF1B2B52),
    navyBadgeFg = Color(0xFFDBEAFE),
    cardBorder = ObsidianBorder,
    canvasTop = ObsidianCanvasTop,
    canvasBottom = ObsidianCanvasBottom,
    topBarStart = ObsidianTopStart,
    topBarMid = ObsidianTopMid,
    topBarEnd = ObsidianTopEnd,
    heroGradientStart = Color(0xFF111829),
    heroGradientMid = Color(0xFF1B2C54),
    heroGradientEnd = Color(0xFF0F4C81),
    heroAccent = Sky300,
    ambientGlowPrimary = IceBlue400.copy(alpha = 0.14f),
    ambientGlowSecondary = IceIndigo400.copy(alpha = 0.11f),
    shimmerHighlight = Sky200.copy(alpha = 0.16f)
)

private val AuroraExtendedColors = SiasnExtendedColors(
    isDark = true,
    themeMode = SiasnThemeMode.AURORA,
    accentPrimary = Teal400,
    info = AuroraCyan300,
    infoContainer = AuroraPrimaryContainer,
    onInfoContainer = Color(0xFFCCFBF1),
    success = Emerald400,
    successContainer = Color(0xFF083A33),
    onSuccessContainer = Emerald200,
    warning = Amber300,
    warningContainer = Color(0xFF3B280D),
    onWarningContainer = Amber200,
    orange = Orange400,
    orangeContainer = Color(0xFF3E190C),
    onOrangeContainer = Orange200,
    purple = AuroraViolet400,
    purpleContainer = AuroraSecondaryContainer,
    onPurpleContainer = Color(0xFFF3E8FF),
    danger = AuroraPink400,
    dangerContainer = Color(0xFF42102E),
    onDangerContainer = Rose200,
    navyBadgeBg = AuroraSecondaryContainer,
    navyBadgeFg = Color(0xFFE9D5FF),
    cardBorder = AuroraBorder,
    canvasTop = AuroraCanvasTop,
    canvasBottom = AuroraCanvasBottom,
    topBarStart = AuroraTopStart,
    topBarMid = AuroraTopMid,
    topBarEnd = AuroraTopEnd,
    heroGradientStart = Color(0xFF1C104A),
    heroGradientMid = Color(0xFF0F4C69),
    heroGradientEnd = Color(0xFF0D8E82),
    heroAccent = AuroraCyan300,
    ambientGlowPrimary = Teal400.copy(alpha = 0.22f),
    ambientGlowSecondary = AuroraViolet400.copy(alpha = 0.18f),
    shimmerHighlight = AuroraCyan300.copy(alpha = 0.22f)
)

val LocalSiasnColors = staticCompositionLocalOf { LightExtendedColors }

object SiasnTheme {
    val colors: SiasnExtendedColors
        @Composable get() = LocalSiasnColors.current
}

private val LightColors = lightColorScheme(
    primary = RoyalBlue600,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Sapphire900,
    secondary = Sky500,
    onSecondary = Color.White,
    secondaryContainer = Sky100,
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Emerald600,
    onTertiary = Color.White,
    tertiaryContainer = Emerald100,
    onTertiaryContainer = Emerald900,
    error = Rose600,
    onError = Color.White,
    errorContainer = Rose100,
    onErrorContainer = Color(0xFF881337),
    background = PorcelainCanvas,
    onBackground = Slate900,
    surface = Color(0xFFF9FBFF),
    onSurface = Slate900,
    surfaceVariant = PorcelainSurfaceVariant,
    onSurfaceVariant = Slate600,
    outline = PorcelainOutline,
    outlineVariant = PorcelainCardBorder
)

private val DarkColors = darkColorScheme(
    primary = IceBlue400,
    onPrimary = Color(0xFF071630),
    primaryContainer = Color(0xFF19305C),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = IceIndigo400,
    onSecondary = Color(0xFF0D0F29),
    secondaryContainer = Color(0xFF21244A),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Emerald400,
    onTertiary = Color(0xFF032119),
    tertiaryContainer = Color(0xFF0A2E25),
    onTertiaryContainer = Emerald200,
    error = Rose400,
    onError = Slate950,
    errorContainer = Color(0xFF3B0E1D),
    onErrorContainer = Rose200,
    background = ObsidianCanvas,
    onBackground = Color(0xFFF4F7FB),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF4F7FB),
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = Color(0xFFA9B4C9),
    outline = Color(0xFF47536E),
    outlineVariant = ObsidianBorder
)

private val AuroraColors = darkColorScheme(
    primary = Teal400,
    onPrimary = Color(0xFF032320),
    primaryContainer = AuroraPrimaryContainer,
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = AuroraViolet400,
    onSecondary = Color(0xFF1F093D),
    secondaryContainer = AuroraSecondaryContainer,
    onSecondaryContainer = Color(0xFFF3E8FF),
    tertiary = Amber300,
    onTertiary = Color(0xFF2E1B02),
    tertiaryContainer = Color(0xFF3B280D),
    onTertiaryContainer = Amber200,
    error = AuroraPink400,
    onError = Color(0xFF2E0419),
    errorContainer = Color(0xFF42102E),
    onErrorContainer = Rose200,
    background = AuroraCanvas,
    onBackground = Color(0xFFF2F6FF),
    surface = AuroraSurface,
    onSurface = Color(0xFFF2F6FF),
    surfaceVariant = AuroraSurfaceVariant,
    onSurfaceVariant = Color(0xFFB4BEE0),
    outline = Color(0xFF4B5599),
    outlineVariant = AuroraBorder
)

val SiasnShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
private fun animateThemeColor(target: Color, label: String): Color {
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = THEME_MORPH_MS, easing = ThemeMorphEasing),
        label = label
    )
    return color
}

@Composable
private fun animatedColorScheme(target: ColorScheme): ColorScheme {
    return target.copy(
        primary = animateThemeColor(target.primary, "cs_primary"),
        onPrimary = animateThemeColor(target.onPrimary, "cs_onPrimary"),
        primaryContainer = animateThemeColor(target.primaryContainer, "cs_primaryContainer"),
        onPrimaryContainer = animateThemeColor(target.onPrimaryContainer, "cs_onPrimaryContainer"),
        secondary = animateThemeColor(target.secondary, "cs_secondary"),
        secondaryContainer = animateThemeColor(target.secondaryContainer, "cs_secondaryContainer"),
        onSecondaryContainer = animateThemeColor(target.onSecondaryContainer, "cs_onSecondaryContainer"),
        background = animateThemeColor(target.background, "cs_background"),
        onBackground = animateThemeColor(target.onBackground, "cs_onBackground"),
        surface = animateThemeColor(target.surface, "cs_surface"),
        onSurface = animateThemeColor(target.onSurface, "cs_onSurface"),
        surfaceVariant = animateThemeColor(target.surfaceVariant, "cs_surfaceVariant"),
        onSurfaceVariant = animateThemeColor(target.onSurfaceVariant, "cs_onSurfaceVariant"),
        outlineVariant = animateThemeColor(target.outlineVariant, "cs_outlineVariant")
    )
}

@Composable
private fun animatedExtendedColors(target: SiasnExtendedColors): SiasnExtendedColors {
    return target.copy(
        accentPrimary = animateThemeColor(target.accentPrimary, "ext_accentPrimary"),
        info = animateThemeColor(target.info, "ext_info"),
        infoContainer = animateThemeColor(target.infoContainer, "ext_infoContainer"),
        onInfoContainer = animateThemeColor(target.onInfoContainer, "ext_onInfoContainer"),
        successContainer = animateThemeColor(target.successContainer, "ext_successContainer"),
        onSuccessContainer = animateThemeColor(target.onSuccessContainer, "ext_onSuccessContainer"),
        purpleContainer = animateThemeColor(target.purpleContainer, "ext_purpleContainer"),
        onPurpleContainer = animateThemeColor(target.onPurpleContainer, "ext_onPurpleContainer"),
        cardBorder = animateThemeColor(target.cardBorder, "ext_cardBorder"),
        canvasTop = animateThemeColor(target.canvasTop, "ext_canvasTop"),
        canvasBottom = animateThemeColor(target.canvasBottom, "ext_canvasBottom"),
        topBarStart = animateThemeColor(target.topBarStart, "ext_topBarStart"),
        topBarMid = animateThemeColor(target.topBarMid, "ext_topBarMid"),
        topBarEnd = animateThemeColor(target.topBarEnd, "ext_topBarEnd"),
        heroGradientStart = animateThemeColor(target.heroGradientStart, "ext_heroStart"),
        heroGradientMid = animateThemeColor(target.heroGradientMid, "ext_heroMid"),
        heroGradientEnd = animateThemeColor(target.heroGradientEnd, "ext_heroEnd"),
        heroAccent = animateThemeColor(target.heroAccent, "ext_heroAccent"),
        ambientGlowPrimary = animateThemeColor(target.ambientGlowPrimary, "ext_glow1"),
        ambientGlowSecondary = animateThemeColor(target.ambientGlowSecondary, "ext_glow2")
    )
}

@Composable
fun SiasnInstansiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    SiasnInstansiTheme(
        themeMode = if (darkTheme) SiasnThemeMode.DARK else SiasnThemeMode.LIGHT,
        content = content
    )
}

@Composable
fun SiasnInstansiTheme(
    themeMode: SiasnThemeMode,
    content: @Composable () -> Unit
) {
    val targetScheme = when (themeMode) {
        SiasnThemeMode.LIGHT -> LightColors
        SiasnThemeMode.DARK -> DarkColors
        SiasnThemeMode.AURORA -> AuroraColors
    }
    val targetExtended = when (themeMode) {
        SiasnThemeMode.LIGHT -> LightExtendedColors
        SiasnThemeMode.DARK -> DarkExtendedColors
        SiasnThemeMode.AURORA -> AuroraExtendedColors
    }
    val colorScheme = animatedColorScheme(targetScheme)
    val extendedColors = animatedExtendedColors(targetExtended)

    CompositionLocalProvider(
        LocalSiasnColors provides extendedColors,
        LocalContentColor provides colorScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SiasnTypography,
            shapes = SiasnShapes,
            content = content
        )
    }
}
