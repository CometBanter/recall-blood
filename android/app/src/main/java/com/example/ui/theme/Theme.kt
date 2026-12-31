package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

private val LightColorScheme = lightColorScheme(
    primary = IrisViolet,
    onPrimary = Color.White,
    primaryContainer = IrisVioletSoft,
    onPrimaryContainer = IrisVioletDeepInk,
    secondary = AcidLimeInk,
    onSecondary = Color.White,
    secondaryContainer = AcidLimeSoft,
    onSecondaryContainer = AcidLimeInk,
    tertiary = CoralInk,
    onTertiary = Color.White,
    tertiaryContainer = CoralSoft,
    onTertiaryContainer = CoralInk,
    background = RecallLightBg,
    onBackground = RecallLightInk,
    surface = RecallLightSurface,
    onSurface = RecallLightInk,
    surfaceVariant = RecallLightSurfaceSubtle,
    onSurfaceVariant = RecallLightMuted,
    outline = RecallLightOutline,
    outlineVariant = RecallLightOutline,
    error = CoralInk,
    onError = Color.White,
    errorContainer = CoralSoft,
    onErrorContainer = CoralInk,
    surfaceContainerLowest = RecallLightSurface,
    surfaceContainerLow = Color(0xFFFCFBF8),
    surfaceContainer = RecallLightSurfaceSubtle,
    surfaceContainerHigh = RecallLightSurfaceHigh,
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7B61FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF271F52),
    onPrimaryContainer = Color(0xFFDAD3FF),
    secondary = Color(0xFFC4F05E),
    onSecondary = Color(0xFF1F3005),
    secondaryContainer = Color(0xFF263310),
    onSecondaryContainer = Color(0xFFD6F785),
    tertiary = Color(0xFFFF8C74),
    onTertiary = Color(0xFF3A120A),
    tertiaryContainer = Color(0xFF3A1E19),
    onTertiaryContainer = Color(0xFFFFB4A4),
    background = RecallDarkBg,
    onBackground = RecallDarkInk,
    surface = RecallDarkSurface,
    onSurface = RecallDarkInk,
    surfaceVariant = RecallDarkSurfaceSubtle,
    onSurfaceVariant = RecallDarkMuted,
    outline = RecallDarkOutline,
    outlineVariant = RecallDarkOutline,
    error = Color(0xFFFF8C74),
    onError = Color(0xFF3A120A),
    errorContainer = Color(0xFF3A1E19),
    onErrorContainer = Color(0xFFFFB4A4),
    surfaceContainerLowest = RecallDarkBg,
    surfaceContainerLow = RecallDarkSurface,
    surfaceContainer = RecallDarkSurfaceSubtle,
    surfaceContainerHigh = RecallDarkSurfaceHigh,
)

private val TrueBlackColorScheme = darkColorScheme(
    primary = Color(0xFF846BFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E1740),
    onPrimaryContainer = Color(0xFFE0DAFF),
    secondary = Color(0xFFCCF765),
    onSecondary = Color(0xFF192604),
    secondaryContainer = Color(0xFF192408),
    onSecondaryContainer = Color(0xFFD9FA8B),
    tertiary = Color(0xFFFF907A),
    onTertiary = Color(0xFF300B05),
    tertiaryContainer = Color(0xFF2A120E),
    onTertiaryContainer = Color(0xFFFFB9AA),
    background = RecallBlackBg,
    onBackground = RecallBlackInk,
    surface = RecallBlackSurface,
    onSurface = RecallBlackInk,
    surfaceVariant = RecallBlackSurfaceSubtle,
    onSurfaceVariant = RecallBlackMuted,
    outline = RecallBlackOutline,
    outlineVariant = RecallBlackOutline,
    error = Color(0xFFFF907A),
    onError = Color(0xFF300B05),
    errorContainer = Color(0xFF2A120E),
    onErrorContainer = Color(0xFFFFB9AA),
    surfaceContainerLowest = RecallBlackBg,
    surfaceContainerLow = RecallBlackSurface,
    surfaceContainer = RecallBlackSurfaceSubtle,
    surfaceContainerHigh = RecallBlackSurfaceHigh,
)

private val RecallShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

val LocalJsonSyntaxPalette = staticCompositionLocalOf { RecallJsonPalette }
val LocalRecallColors = staticCompositionLocalOf { LightRecallSemantic }

@Composable
fun Form2JsonTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    trueBlack: Boolean = false,
    fontScaleMultiplier: Float = 1f,
    forceRtl: Boolean = false,
    strings: RecallStrings = if (forceRtl) ArabicRecallStrings else EnglishRecallStrings,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val useTrueBlack = useDark && trueBlack

    val colorScheme = when {
        useTrueBlack -> TrueBlackColorScheme
        useDark -> DarkColorScheme
        else -> LightColorScheme
    }
    val semanticColors = when {
        useTrueBlack -> TrueBlackRecallSemantic
        useDark -> DarkRecallSemantic
        else -> LightRecallSemantic
    }
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScaleMultiplier.coerceIn(0.85f, 1.3f)),
    )
    val layoutDir = if (forceRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalJsonSyntaxPalette provides RecallJsonPalette,
        LocalRecallColors provides semanticColors,
        LocalRecallStrings provides strings,
        LocalDensity provides scaledDensity,
        LocalLayoutDirection provides layoutDir,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = RecallShapes,
            content = content,
        )
    }
}
