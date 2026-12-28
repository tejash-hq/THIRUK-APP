package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.astro.AppLanguage
import com.example.data.ThemePalette
import com.example.data.ThemePreference

@Immutable
data class JyotishColors(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val elevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentGold: Color,       // Active palette primary accent
    val accentIndigo: Color,     // Active palette secondary accent
    val onAccentPrimary: Color,  // High-contrast ink on accentPrimary fills
    val lagnaStroke: Color
)

/** Whisper-thin architectural specular hairline border for top-level cards. */
fun JyotishColors.cardHairlineBorder(): BorderStroke =
    BorderStroke(0.5.dp, if (isDark) Color.White.copy(alpha = 0.06f) else border.copy(alpha = 0.55f))

/** Crisp architectural hairline color for internal Rasi chart cell divisions. */
fun JyotishColors.chartHairlineColor(): Color =
    border.copy(alpha = if (isDark) 0.65f else 0.85f)

/** Sleek borderless filled text field palette matching InputSelectorBox tiles. */
@Composable
fun jyotishFilledTextFieldColors(colors: JyotishColors = LocalJyotishColors.current): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.elevated,
        unfocusedContainerColor = colors.elevated,
        disabledContainerColor = colors.elevated.copy(alpha = 0.6f),
        errorContainerColor = colors.elevated,
        unfocusedBorderColor = Color.Transparent,
        focusedBorderColor = colors.accentGold.copy(alpha = 0.65f),
        disabledBorderColor = Color.Transparent,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary
    )

private val DefaultDarkSpec = resolvePaletteSpec(ThemePalette.CELESTIAL_GOLD, isDark = true)

val LocalJyotishColors = staticCompositionLocalOf {
    JyotishColors(
        isDark = true,
        background = DefaultDarkSpec.background,
        card = DefaultDarkSpec.card,
        elevated = DefaultDarkSpec.elevated,
        border = DefaultDarkSpec.border,
        textPrimary = DefaultDarkSpec.textPrimary,
        textSecondary = DefaultDarkSpec.textSecondary,
        accentGold = DefaultDarkSpec.accentPrimary,
        accentIndigo = DefaultDarkSpec.accentSecondary,
        onAccentPrimary = DefaultDarkSpec.onAccentPrimary,
        lagnaStroke = DefaultDarkSpec.lagnaStroke
    )
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EN }

@Composable
fun ThirukanidhaTheme(
    themePreference: ThemePreference,
    themePalette: ThemePalette,
    language: AppLanguage,
    isRadialWipeActive: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }

    val target = remember(themePalette, isDark) { resolvePaletteSpec(themePalette, isDark) }
    val bg: Color
    val card: Color
    val elevated: Color
    val border: Color
    val textPrimary: Color
    val textSecondary: Color
    val accentPrimary: Color
    val accentSecondary: Color
    val onAccentPrimary: Color
    val lagnaStroke: Color

    if (isRadialWipeActive) {
        bg = target.background
        card = target.card
        elevated = target.elevated
        border = target.border
        textPrimary = target.textPrimary
        textSecondary = target.textSecondary
        accentPrimary = target.accentPrimary
        accentSecondary = target.accentSecondary
        onAccentPrimary = target.onAccentPrimary
        lagnaStroke = target.lagnaStroke
    } else {
        val animSpec = remember { tween<Color>(durationMillis = 180) }
        bg = animateColorAsState(target.background, animSpec, label = "bg").value
        card = animateColorAsState(target.card, animSpec, label = "card").value
        elevated = animateColorAsState(target.elevated, animSpec, label = "elevated").value
        border = animateColorAsState(target.border, animSpec, label = "border").value
        textPrimary = animateColorAsState(target.textPrimary, animSpec, label = "textP").value
        textSecondary = animateColorAsState(target.textSecondary, animSpec, label = "textS").value
        accentPrimary = animateColorAsState(target.accentPrimary, animSpec, label = "accentP").value
        accentSecondary = animateColorAsState(target.accentSecondary, animSpec, label = "accentS").value
        onAccentPrimary = animateColorAsState(target.onAccentPrimary, animSpec, label = "onAccentP").value
        lagnaStroke = animateColorAsState(target.lagnaStroke, animSpec, label = "lagna").value
    }

    val extended = JyotishColors(
        isDark = isDark,
        background = bg,
        card = card,
        elevated = elevated,
        border = border,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        accentGold = accentPrimary,
        accentIndigo = accentSecondary,
        onAccentPrimary = onAccentPrimary,
        lagnaStroke = lagnaStroke
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accentPrimary,
            onPrimary = onAccentPrimary,
            secondary = accentSecondary,
            onSecondary = bg,
            background = bg,
            onBackground = textPrimary,
            surface = card,
            onSurface = textPrimary,
            surfaceVariant = elevated,
            onSurfaceVariant = textSecondary,
            outline = border
        )
    } else {
        lightColorScheme(
            primary = accentPrimary,
            onPrimary = onAccentPrimary,
            secondary = accentSecondary,
            onSecondary = Color.White,
            background = bg,
            onBackground = textPrimary,
            surface = card,
            onSurface = textPrimary,
            surfaceVariant = elevated,
            onSurfaceVariant = textSecondary,
            outline = border
        )
    }

    val typography = remember(language) { buildJyotishTypography(language) }
    val currentDensity = LocalDensity.current
    val clampedDensity = remember(currentDensity) {
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale.coerceIn(0.85f, 1.25f)
        )
    }

    CompositionLocalProvider(
        LocalJyotishColors provides extended,
        LocalAppLanguage provides language,
        LocalDensity provides clampedDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
