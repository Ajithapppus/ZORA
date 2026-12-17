package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private fun SomnaColors.toMaterialColorScheme(isLight: Boolean = false): ColorScheme =
    if (isLight) {
        lightColorScheme(
            primary = primaryPurple,
            onPrimary = onAccent,
            primaryContainer = deepViolet,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = inversePrimary,
            secondary = recoveryTeal,
            onSecondary = onAccent,
            secondaryContainer = tealContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = secondaryPurple,
            onTertiary = onAccent,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = textPrimary,
            surface = background,
            onSurface = textPrimary,
            surfaceVariant = elevatedCard,
            onSurfaceVariant = textSecondary,
            surfaceTint = primaryPurple,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            error = softRose,
            onError = onAccent,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            outline = border,
            outlineVariant = outlineVariant,
            scrim = scrim,
            surfaceBright = surfaceBright,
            surfaceDim = secondaryBg,
            surfaceContainerLowest = card,
            surfaceContainerLow = secondaryBg,
            surfaceContainer = card,
            surfaceContainerHigh = elevatedCard,
            surfaceContainerHighest = deepViolet
        )
    } else {
        darkColorScheme(
            primary = primaryPurple,
            onPrimary = onAccent,
            primaryContainer = deepViolet,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = inversePrimary,
            secondary = recoveryTeal,
            onSecondary = onAccent,
            secondaryContainer = tealContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = secondaryPurple,
            onTertiary = onAccent,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = textPrimary,
            surface = background,
            onSurface = textPrimary,
            surfaceVariant = elevatedCard,
            onSurfaceVariant = textSecondary,
            surfaceTint = primaryPurple,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            error = softRose,
            onError = onAccent,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            outline = border,
            outlineVariant = outlineVariant,
            scrim = scrim,
            surfaceBright = surfaceBright,
            surfaceDim = background,
            surfaceContainerLowest = background,
            surfaceContainerLow = secondaryBg,
            surfaceContainer = card,
            surfaceContainerHigh = elevatedCard,
            surfaceContainerHighest = deepViolet
        )
    }

val SomnaAmoledColorScheme: ColorScheme = StandardAmoledPalette.toMaterialColorScheme(isLight = false)

val SomnaNightModeColorScheme: ColorScheme = HighContrastNightPalette.toMaterialColorScheme(isLight = false)

val SomnaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SomnaTheme(
    themeOption: SomnaThemeOption = SomnaThemeOption.CORAL_AMOLED,
    customAccentArgb: Long? = null,
    nightMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = resolveSomnaPalette(
        themeOption = themeOption,
        nightMode = nightMode,
        customAccentArgb = customAccentArgb
    )
    val isLightAppearance = !nightMode && themeOption.isLight
    val colorScheme = palette.toMaterialColorScheme(isLight = isLightAppearance)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = isLightAppearance
                    isAppearanceLightNavigationBars = isLightAppearance
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalSomnaColors provides palette,
        LocalSomnaThemeOption provides themeOption,
        LocalCustomAccentArgb provides customAccentArgb,
        LocalIsNightMode provides nightMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SomnaTypography,
            shapes = SomnaShapes,
            content = content
        )
    }
}
