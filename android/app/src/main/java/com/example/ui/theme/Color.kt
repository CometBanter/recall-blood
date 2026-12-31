package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Recall Brand Accents — Electric Iris Violet, Acid Chartreuse Lime, Soft Coral Peach
val IrisViolet = Color(0xFF5B3DF5)
val IrisVioletBright = Color(0xFF7B5CFA)
val IrisVioletSoft = Color(0xFFEBE6FF)
val IrisVioletDeepInk = Color(0xFF2B1896)

val AcidLime = Color(0xFFC9F269)
val AcidLimeSoft = Color(0xFFEBF8C7)
val AcidLimeInk = Color(0xFF2E4705)
val AcidLimeDark = Color(0xFFA9DC38)

val CoralPeach = Color(0xFFF6A593)
val CoralSoft = Color(0xFFFCEAE5)
val CoralInk = Color(0xFF9E2F1B)

val SkySoft = Color(0xFFE3F0FC)
val SkyInk = Color(0xFF1D4E80)

// LIGHT THEME (Warm alabaster cream canvas matching Recall PDF)
val RecallLightBg = Color(0xFFF8F6F1)
val RecallLightSurface = Color(0xFFFFFFFF)
val RecallLightSurfaceSubtle = Color(0xFFEFEDE6)
val RecallLightSurfaceHigh = Color(0xFFE6E2D8)
val RecallLightInk = Color(0xFF151412)
val RecallLightMuted = Color(0xFF6B6860)
val RecallLightOutline = Color(0xFFE4E0D6)

// DARK THEME (Warm obsidian charcoal)
val RecallDarkBg = Color(0xFF111115)
val RecallDarkSurface = Color(0xFF1B1B22)
val RecallDarkSurfaceSubtle = Color(0xFF25252F)
val RecallDarkSurfaceHigh = Color(0xFF30303C)
val RecallDarkInk = Color(0xFFF4F3EE)
val RecallDarkMuted = Color(0xFF9E9B92)
val RecallDarkOutline = Color(0xFF2D2D38)

// TRUE BLACK OLED THEME (Pure #000000 behind ultra-deep carbon cards)
val RecallBlackBg = Color(0xFF000000)
val RecallBlackSurface = Color(0xFF0D0D10)
val RecallBlackSurfaceSubtle = Color(0xFF17171D)
val RecallBlackSurfaceHigh = Color(0xFF22222B)
val RecallBlackInk = Color(0xFFFFFFFF)
val RecallBlackMuted = Color(0xFFA1A1AA)
val RecallBlackOutline = Color(0xFF23232C)

// Semantic Extra Colors passed via CompositionLocal
data class RecallSemanticColors(
    val lime: Color,
    val limeContainer: Color,
    val onLimeContainer: Color,
    val coral: Color,
    val coralContainer: Color,
    val onCoralContainer: Color,
    val skyContainer: Color,
    val onSkyContainer: Color,
    val violetSoft: Color,
    val onVioletSoft: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroOrb: Color,
    val isTrueBlack: Boolean,
)

val LightRecallSemantic = RecallSemanticColors(
    lime = AcidLime,
    limeContainer = AcidLimeSoft,
    onLimeContainer = AcidLimeInk,
    coral = CoralPeach,
    coralContainer = CoralSoft,
    onCoralContainer = CoralInk,
    skyContainer = SkySoft,
    onSkyContainer = SkyInk,
    violetSoft = IrisVioletSoft,
    onVioletSoft = IrisViolet,
    heroStart = IrisViolet,
    heroEnd = IrisVioletBright,
    heroOrb = Color(0xFF8C72FF),
    isTrueBlack = false,
)

val DarkRecallSemantic = RecallSemanticColors(
    lime = Color(0xFFC4F05E),
    limeContainer = Color(0xFF263310),
    onLimeContainer = Color(0xFFD6F785),
    coral = Color(0xFFFF8C74),
    coralContainer = Color(0xFF3A1E19),
    onCoralContainer = Color(0xFFFFB4A4),
    skyContainer = Color(0xFF142A40),
    onSkyContainer = Color(0xFF9ACBFF),
    violetSoft = Color(0xFF271F52),
    onVioletSoft = Color(0xFFBBAEFF),
    heroStart = Color(0xFF4F32DE),
    heroEnd = Color(0xFF7254F5),
    heroOrb = Color(0xFF8F76FF),
    isTrueBlack = false,
)

val TrueBlackRecallSemantic = RecallSemanticColors(
    lime = Color(0xFFCCF765),
    limeContainer = Color(0xFF192408),
    onLimeContainer = Color(0xFFD9FA8B),
    coral = Color(0xFFFF907A),
    coralContainer = Color(0xFF2A120E),
    onCoralContainer = Color(0xFFFFB9AA),
    skyContainer = Color(0xFF0E2033),
    onSkyContainer = Color(0xFF9ED0FF),
    violetSoft = Color(0xFF1E1740),
    onVioletSoft = Color(0xFFC4B8FF),
    heroStart = Color(0xFF4C2FE0),
    heroEnd = Color(0xFF6B4CF5),
    heroOrb = Color(0xFF896FFF),
    isTrueBlack = true,
)

// Syntax highlighting tokens for JSON preview
data class JsonSyntaxPalette(
    val background: Color,
    val key: Color,
    val stringValue: Color,
    val numberValue: Color,
    val booleanNull: Color,
    val punctuation: Color,
    val lineNumber: Color,
)

val RecallJsonPalette = JsonSyntaxPalette(
    background = Color(0xFF151412),
    key = Color(0xFFC9F269),
    stringValue = Color(0xFFEDEBE4),
    numberValue = Color(0xFFA794FF),
    booleanNull = Color(0xFFF6A593),
    punctuation = Color(0xFF7F7B72),
    lineNumber = Color(0xFF57544D),
)
