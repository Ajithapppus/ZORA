package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Pure #000000 AMOLED Black Canvas shared across dark AMOLED palettes & Night Mode
val AmoledBlack = Color(0xFF000000)

@Immutable
data class SomnaColors(
    val background: Color,
    val secondaryBg: Color,
    val card: Color,
    val elevatedCard: Color,
    val surfaceBright: Color,
    val primaryPurple: Color,
    val secondaryPurple: Color,
    val deepViolet: Color,
    val onPrimaryContainer: Color,
    val inversePrimary: Color,
    val recoveryTeal: Color,
    val tealContainer: Color,
    val onSecondaryContainer: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val outlineVariant: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val scrim: Color,
    val warningAmber: Color,
    val softRose: Color,
    val deepSleepBlue: Color,
    val remViolet: Color,
    val lightSleepCyan: Color,
    val awakeAmber: Color
)

enum class SomnaThemeOption(
    val displayName: String,
    val subtitle: String,
    val isLight: Boolean = false
) {
    CORAL_AMOLED("Coral AMOLED", "True black & coral-rose"),
    MIDNIGHT_INDIGO("Midnight Indigo", "True black & electric violet"),
    AURORA_TEAL("Aurora Emerald", "True black & bioluminescent mint"),
    DAYLIGHT_MIST("Daylight Crisp", "Clean light surface for daytime", isLight = true);

    companion object {
        fun fromRaw(raw: String?): SomnaThemeOption =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CORAL_AMOLED
    }
}

// Standard ORVI AMOLED Dark Palette (True #000000 + Luminous Coral-Rose)
val StandardAmoledPalette = SomnaColors(
    background = AmoledBlack,
    secondaryBg = Color(0xFF050506),
    card = Color(0xFF0B080A),
    elevatedCard = Color(0xFF140D10),
    surfaceBright = Color(0xFF211418),
    primaryPurple = Color(0xFFFF6B7A),
    secondaryPurple = Color(0xFFFF8F9B),
    deepViolet = Color(0xFF2E0E15),
    onPrimaryContainer = Color(0xFFFFDCE0),
    inversePrimary = Color(0xFFB8293D),
    recoveryTeal = Color(0xFFFF5263),
    tealContainer = Color(0xFF280B11),
    onSecondaryContainer = Color(0xFFFFD6DA),
    tertiaryContainer = Color(0xFF38141C),
    onTertiaryContainer = Color(0xFFFFE2E5),
    onAccent = Color(0xFF120306),
    textPrimary = Color(0xFFFAFAFC),
    textSecondary = Color(0xFFD6BFC3),
    border = Color(0xFF2E171C),
    outlineVariant = Color(0xFF1E0F13),
    errorContainer = Color(0xFF3D0C17),
    onErrorContainer = Color(0xFFFFD9DF),
    inverseSurface = Color(0xFFF5ECEE),
    inverseOnSurface = Color(0xFF0A0607),
    scrim = AmoledBlack,
    warningAmber = Color(0xFFFF9671),
    softRose = Color(0xFFFF4D6D),
    deepSleepBlue = Color(0xFFFF4757),
    remViolet = Color(0xFFFF758F),
    lightSleepCyan = Color(0xFFFFA6B2),
    awakeAmber = Color(0xFFFFC2C9)
)

// Midnight Indigo AMOLED Palette (True #000000 + Electric Violet & Aqua)
val MidnightIndigoPalette = SomnaColors(
    background = AmoledBlack,
    secondaryBg = Color(0xFF06060B),
    card = Color(0xFF0C0C15),
    elevatedCard = Color(0xFF141424),
    surfaceBright = Color(0xFF202038),
    primaryPurple = Color(0xFF8B7CFF),
    secondaryPurple = Color(0xFFB0A5FF),
    deepViolet = Color(0xFF1E1B42),
    onPrimaryContainer = Color(0xFFE7E4FF),
    inversePrimary = Color(0xFF4F3EE0),
    recoveryTeal = Color(0xFF43E8D8),
    tealContainer = Color(0xFF0C2B2A),
    onSecondaryContainer = Color(0xFFCFFAF5),
    tertiaryContainer = Color(0xFF292454),
    onTertiaryContainer = Color(0xFFEDE9FF),
    onAccent = Color(0xFF090718),
    textPrimary = Color(0xFFF7F7FC),
    textSecondary = Color(0xFFC5C3DC),
    border = Color(0xFF2A2945),
    outlineVariant = Color(0xFF1B1A30),
    errorContainer = Color(0xFF3E1020),
    onErrorContainer = Color(0xFFFFDCE2),
    inverseSurface = Color(0xFFF0EFFA),
    inverseOnSurface = Color(0xFF090910),
    scrim = AmoledBlack,
    warningAmber = Color(0xFFFFB454),
    softRose = Color(0xFFFF5C8A),
    deepSleepBlue = Color(0xFF5E6BFF),
    remViolet = Color(0xFFA78BFA),
    lightSleepCyan = Color(0xFF5EEAD4),
    awakeAmber = Color(0xFFFDE047)
)

// Aurora Emerald AMOLED Palette (True #000000 + Bioluminescent Mint & Sky)
val AuroraTealPalette = SomnaColors(
    background = AmoledBlack,
    secondaryBg = Color(0xFF040807),
    card = Color(0xFF08100E),
    elevatedCard = Color(0xFF0F1D19),
    surfaceBright = Color(0xFF182E28),
    primaryPurple = Color(0xFF2EE6A8),
    secondaryPurple = Color(0xFF72F2C8),
    deepViolet = Color(0xFF0C2E24),
    onPrimaryContainer = Color(0xFFD6FFF0),
    inversePrimary = Color(0xFF0E8C62),
    recoveryTeal = Color(0xFF38BDF8),
    tealContainer = Color(0xFF0B2533),
    onSecondaryContainer = Color(0xFFD6F1FF),
    tertiaryContainer = Color(0xFF12362C),
    onTertiaryContainer = Color(0xFFE0FFF4),
    onAccent = Color(0xFF03140E),
    textPrimary = Color(0xFFF4FBF9),
    textSecondary = Color(0xFFB8D6CE),
    border = Color(0xFF1D3B32),
    outlineVariant = Color(0xFF132620),
    errorContainer = Color(0xFF3D101B),
    onErrorContainer = Color(0xFFFFD9E0),
    inverseSurface = Color(0xFFEAF7F3),
    inverseOnSurface = Color(0xFF050B09),
    scrim = AmoledBlack,
    warningAmber = Color(0xFFFFB74D),
    softRose = Color(0xFFFF6B81),
    deepSleepBlue = Color(0xFF2DD4BF),
    remViolet = Color(0xFF38BDF8),
    lightSleepCyan = Color(0xFF99F6E4),
    awakeAmber = Color(0xFFFCD34D)
)

// Daylight Crisp Light Palette (Clean Daytime Surface + Vivid Coral-Crimson)
val DaylightCrispPalette = SomnaColors(
    background = Color(0xFFF6F7FB),
    secondaryBg = Color(0xFFEEF1F8),
    card = Color(0xFFFFFFFF),
    elevatedCard = Color(0xFFF0F3FA),
    surfaceBright = Color(0xFFFFFFFF),
    primaryPurple = Color(0xFFD93B52),
    secondaryPurple = Color(0xFF5B4FE6),
    deepViolet = Color(0xFFFFE4E8),
    onPrimaryContainer = Color(0xFF4A0A16),
    inversePrimary = Color(0xFFFF8F9B),
    recoveryTeal = Color(0xFF0B8A75),
    tealContainer = Color(0xFFD9F7F1),
    onSecondaryContainer = Color(0xFF063A31),
    tertiaryContainer = Color(0xFFE7E4FF),
    onTertiaryContainer = Color(0xFF1F1766),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF11131A),
    textSecondary = Color(0xFF4E5568),
    border = Color(0xFFD5DCE8),
    outlineVariant = Color(0xFFE5EAF2),
    errorContainer = Color(0xFFFFDAD9),
    onErrorContainer = Color(0xFF5F0E16),
    inverseSurface = Color(0xFF1A1D26),
    inverseOnSurface = Color(0xFFF5F6FA),
    scrim = AmoledBlack,
    warningAmber = Color(0xFFD97706),
    softRose = Color(0xFFD92647),
    deepSleepBlue = Color(0xFF3B5BDB),
    remViolet = Color(0xFF7950F2),
    lightSleepCyan = Color(0xFF0CA678),
    awakeAmber = Color(0xFFE67700)
)

// High-Contrast Night Mode Palette (True #000000 + Warm Low-Glare Amber + Crisp High-Contrast Text & Outlines)
val HighContrastNightPalette = SomnaColors(
    background = AmoledBlack,
    secondaryBg = Color(0xFF040404),
    card = Color(0xFF080705),
    elevatedCard = Color(0xFF13100B),
    surfaceBright = Color(0xFF221B11),
    primaryPurple = Color(0xFFFFB84D),
    secondaryPurple = Color(0xFFFFCA7A),
    deepViolet = Color(0xFF2B1E09),
    onPrimaryContainer = Color(0xFFFFF0D4),
    inversePrimary = Color(0xFF99620B),
    recoveryTeal = Color(0xFFFFD166),
    tealContainer = Color(0xFF261C07),
    onSecondaryContainer = Color(0xFFFFF3CC),
    tertiaryContainer = Color(0xFF33240C),
    onTertiaryContainer = Color(0xFFFFEBC2),
    onAccent = AmoledBlack,
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFE5DCC8),
    border = Color(0xFF6B532E),
    outlineVariant = Color(0xFF3D2F19),
    errorContainer = Color(0xFF421010),
    onErrorContainer = Color(0xFFFFE0E0),
    inverseSurface = Color(0xFFFFFBF2),
    inverseOnSurface = AmoledBlack,
    scrim = AmoledBlack,
    warningAmber = Color(0xFFFFC857),
    softRose = Color(0xFFFF6E6E),
    deepSleepBlue = Color(0xFFFF8C42),
    remViolet = Color(0xFFFFB84D),
    lightSleepCyan = Color(0xFFFFE0A3),
    awakeAmber = Color(0xFFFF6E6E)
)

fun SomnaThemeOption.palette(): SomnaColors = when (this) {
    SomnaThemeOption.CORAL_AMOLED -> StandardAmoledPalette
    SomnaThemeOption.MIDNIGHT_INDIGO -> MidnightIndigoPalette
    SomnaThemeOption.AURORA_TEAL -> AuroraTealPalette
    SomnaThemeOption.DAYLIGHT_MIST -> DaylightCrispPalette
}

fun resolveSomnaPalette(
    themeOption: SomnaThemeOption,
    nightMode: Boolean,
    customAccentArgb: Long? = null
): SomnaColors {
    if (nightMode) return HighContrastNightPalette
    val base = themeOption.palette()
    val custom = customAccentArgb ?: return base
    return base.withCustomAccent(Color(custom.toInt()), isLightTheme = themeOption.isLight)
}

fun SomnaColors.withCustomAccent(accentColor: Color, isLightTheme: Boolean): SomnaColors {
    val hsv = colorToHsv(accentColor)
    val baseHue = hsv[0]
    val baseSat = hsv[1].coerceAtLeast(0.25f)
    val secondaryHue = (baseHue + 22f) % 360f
    val complementaryHue = (baseHue + 150f) % 360f

    val safePrimary = if (isLightTheme) {
        hsvToColor(baseHue, baseSat.coerceIn(0.45f, 0.95f), hsv[2].coerceIn(0.32f, 0.78f))
    } else {
        hsvToColor(baseHue, baseSat.coerceIn(0.35f, 0.95f), hsv[2].coerceIn(0.62f, 1.0f))
    }

    val safeSecondary = if (isLightTheme) {
        hsvToColor(secondaryHue, (baseSat * 0.85f).coerceIn(0.40f, 0.90f), 0.52f)
    } else {
        hsvToColor(secondaryHue, (baseSat * 0.75f).coerceIn(0.28f, 0.85f), 0.96f)
    }

    val safeRecovery = if (isLightTheme) {
        hsvToColor(complementaryHue, 0.72f, 0.54f)
    } else {
        hsvToColor(complementaryHue, 0.68f, 0.92f)
    }

    val onAccentColor = if (relativeLuminance(safePrimary) > 0.42f) {
        Color(0xFF0A0A0D)
    } else {
        Color(0xFFFFFFFF)
    }

    return if (isLightTheme) {
        copy(
            primaryPurple = safePrimary,
            secondaryPurple = safeSecondary,
            deepViolet = blendColors(safePrimary, Color(0xFFFFFFFF), 0.86f),
            onPrimaryContainer = blendColors(safePrimary, Color(0xFF000000), 0.55f),
            inversePrimary = blendColors(safePrimary, Color(0xFFFFFFFF), 0.35f),
            recoveryTeal = safeRecovery,
            tealContainer = blendColors(safeRecovery, Color(0xFFFFFFFF), 0.84f),
            onSecondaryContainer = blendColors(safeRecovery, Color(0xFF000000), 0.55f),
            tertiaryContainer = blendColors(safeSecondary, Color(0xFFFFFFFF), 0.84f),
            onTertiaryContainer = blendColors(safeSecondary, Color(0xFF000000), 0.55f),
            onAccent = onAccentColor,
            border = blendColors(safePrimary, Color(0xFFD5DCE8), 0.78f),
            remViolet = safeSecondary
        )
    } else {
        copy(
            card = blendColors(safePrimary, AmoledBlack, 0.94f),
            elevatedCard = blendColors(safePrimary, AmoledBlack, 0.89f),
            surfaceBright = blendColors(safePrimary, AmoledBlack, 0.83f),
            primaryPurple = safePrimary,
            secondaryPurple = safeSecondary,
            deepViolet = blendColors(safePrimary, AmoledBlack, 0.80f),
            onPrimaryContainer = blendColors(safePrimary, Color(0xFFFFFFFF), 0.80f),
            inversePrimary = blendColors(safePrimary, AmoledBlack, 0.35f),
            recoveryTeal = safeRecovery,
            tealContainer = blendColors(safeRecovery, AmoledBlack, 0.82f),
            onSecondaryContainer = blendColors(safeRecovery, Color(0xFFFFFFFF), 0.78f),
            tertiaryContainer = blendColors(safeSecondary, AmoledBlack, 0.78f),
            onTertiaryContainer = blendColors(safeSecondary, Color(0xFFFFFFFF), 0.82f),
            onAccent = onAccentColor,
            border = blendColors(safePrimary, Color(0xFF1F1F24), 0.74f),
            outlineVariant = blendColors(safePrimary, AmoledBlack, 0.88f),
            remViolet = safeSecondary
        )
    }
}

fun colorToHsv(color: Color): FloatArray {
    val r = color.red.coerceIn(0f, 1f)
    val g = color.green.coerceIn(0f, 1f)
    val b = color.blue.coerceIn(0f, 1f)
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val hue = when {
        delta <= 1e-5f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val sat = if (max <= 1e-5f) 0f else delta / max
    return floatArrayOf(hue, sat, max)
}

fun hsvToColor(hue: Float, saturation: Float, value: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f
    )
}

fun formatColorHex(argb: Long): String {
    val rgb = (argb and 0xFFFFFFL).toInt()
    return String.format("#%06X", rgb)
}

fun parseColorHex(raw: String): Long? {
    val cleaned = raw.trim().removePrefix("#").uppercase()
    if (cleaned.length != 6) return null
    val parsed = cleaned.toLongOrNull(16) ?: return null
    return 0xFF000000L or parsed
}

private fun blendColors(from: Color, to: Color, toRatio: Float): Color {
    val ratio = toRatio.coerceIn(0f, 1f)
    val inv = 1f - ratio
    return Color(
        red = from.red * inv + to.red * ratio,
        green = from.green * inv + to.green * ratio,
        blue = from.blue * inv + to.blue * ratio,
        alpha = 1f
    )
}

private fun relativeLuminance(color: Color): Float {
    return 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
}

val LocalSomnaColors = staticCompositionLocalOf { StandardAmoledPalette }
val LocalSomnaThemeOption = staticCompositionLocalOf { SomnaThemeOption.CORAL_AMOLED }
val LocalCustomAccentArgb = staticCompositionLocalOf<Long?> { null }
val LocalIsNightMode = staticCompositionLocalOf { false }

val SomnaBackground: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.background
val SomnaScrim: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.scrim
val SomnaSecondaryBg: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.secondaryBg
val SomnaCard: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.card
val SomnaElevatedCard: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.elevatedCard
val SomnaSurfaceBright: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.surfaceBright

val SomnaPrimaryPurple: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.primaryPurple
val SomnaSecondaryPurple: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.secondaryPurple
val SomnaDeepViolet: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.deepViolet
val SomnaOnPrimaryContainer: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.onPrimaryContainer
val SomnaInversePrimary: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.inversePrimary

val SomnaRecoveryTeal: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.recoveryTeal
val SomnaTealContainer: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.tealContainer
val SomnaOnSecondaryContainer: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.onSecondaryContainer

val SomnaTertiaryContainer: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.tertiaryContainer
val SomnaOnTertiaryContainer: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.onTertiaryContainer

val SomnaOnAccent: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.onAccent

val SomnaTextPrimary: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.textPrimary
val SomnaTextSecondary: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.textSecondary
val SomnaBorder: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.border
val SomnaOutlineVariant: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.outlineVariant

val SomnaErrorContainer: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.errorContainer
val SomnaOnErrorContainer: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.onErrorContainer

val SomnaInverseSurface: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.inverseSurface
val SomnaInverseOnSurface: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.inverseOnSurface

val SomnaWarningAmber: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.warningAmber
val SomnaSoftRose: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.softRose
val SomnaDeepSleepBlue: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.deepSleepBlue
val SomnaRemViolet: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.remViolet
val SomnaLightSleepCyan: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.lightSleepCyan
val SomnaAwakeAmber: Color @Composable @ReadOnlyComposable get() = LocalSomnaColors.current.awakeAmber
