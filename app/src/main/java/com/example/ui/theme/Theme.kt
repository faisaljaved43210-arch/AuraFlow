package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AuraDarkColorScheme = darkColorScheme(
    primary = AuraGreen,
    onPrimary = AuraBlack,
    primaryContainer = AuraGreenContainer,
    onPrimaryContainer = AuraGreenBright,
    secondary = AuraPink,
    onSecondary = AuraBlack,
    secondaryContainer = AuraPinkContainer,
    onSecondaryContainer = AuraPinkBright,
    tertiary = AuraGold,
    onTertiary = AuraBlack,
    background = AuraBlack,
    onBackground = AuraWhite,
    surface = AuraObsidian,
    onSurface = AuraWhite,
    surfaceVariant = AuraSurfaceElevated,
    onSurfaceVariant = AuraTextSecondary,
    surfaceContainerLowest = AuraBlack,
    surfaceContainerLow = AuraObsidian,
    surfaceContainer = AuraSurface,
    surfaceContainerHigh = AuraSurfaceElevated,
    surfaceContainerHighest = AuraSurfaceHigh,
    outline = AuraOutline,
    outlineVariant = AuraOutlineSubtle,
    error = AuraError,
    onError = AuraBlack,
    errorContainer = AuraErrorContainer,
    onErrorContainer = AuraError,
)

private val AuraLightColorScheme = lightColorScheme(
    primary = AuraLightGreen,
    onPrimary = Color.White,
    primaryContainer = AuraLightGreenContainer,
    onPrimaryContainer = Color(0xFF044A20),
    secondary = AuraLightPink,
    onSecondary = Color.White,
    secondaryContainer = AuraLightPinkContainer,
    onSecondaryContainer = Color(0xFF6B0939),
    tertiary = AuraGoldDeep,
    onTertiary = Color.White,
    background = AuraLightBg,
    onBackground = AuraLightInk,
    surface = AuraLightSurface,
    onSurface = AuraLightInk,
    surfaceVariant = AuraLightSurfaceElevated,
    onSurfaceVariant = AuraLightInkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = AuraLightSurface,
    surfaceContainer = AuraLightSurface,
    surfaceContainerHigh = AuraLightSurfaceElevated,
    surfaceContainerHighest = AuraLightSurfaceHigh,
    outline = AuraLightOutline,
    outlineVariant = AuraLightOutlineSubtle,
    error = AuraLightError,
    onError = Color.White,
    errorContainer = AuraLightErrorContainer,
    onErrorContainer = AuraLightError,
)

@Immutable
data class AuraExtraColors(
    val isDark: Boolean = true,
    val textTertiary: Color = AuraTextTertiary,
    val cardBg: Color = AuraSurface,
    val elevatedCardBg: Color = AuraSurfaceElevated,
    val accentBlue: Color = AuraBlue,
)

val LocalAuraExtraColors = staticCompositionLocalOf { AuraExtraColors() }

object AuraThemeExtras {
    val colors: AuraExtraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAuraExtraColors.current
}

val AuraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 260)
    return target.copy(
        primary = animateColorAsState(target.primary, spec, label = "primary").value,
        onPrimary = animateColorAsState(target.onPrimary, spec, label = "onPrimary").value,
        primaryContainer = animateColorAsState(target.primaryContainer, spec, label = "primaryC").value,
        onPrimaryContainer = animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryC").value,
        secondary = animateColorAsState(target.secondary, spec, label = "secondary").value,
        onSecondary = animateColorAsState(target.onSecondary, spec, label = "onSecondary").value,
        secondaryContainer = animateColorAsState(target.secondaryContainer, spec, label = "secondaryC").value,
        onSecondaryContainer = animateColorAsState(target.onSecondaryContainer, spec, label = "onSecondaryC").value,
        background = animateColorAsState(target.background, spec, label = "background").value,
        onBackground = animateColorAsState(target.onBackground, spec, label = "onBackground").value,
        surface = animateColorAsState(target.surface, spec, label = "surface").value,
        onSurface = animateColorAsState(target.onSurface, spec, label = "onSurface").value,
        surfaceVariant = animateColorAsState(target.surfaceVariant, spec, label = "surfaceV").value,
        onSurfaceVariant = animateColorAsState(target.onSurfaceVariant, spec, label = "onSurfaceV").value,
        surfaceContainer = animateColorAsState(target.surfaceContainer, spec, label = "surfaceC").value,
        surfaceContainerHigh = animateColorAsState(target.surfaceContainerHigh, spec, label = "surfaceCH").value,
        outline = animateColorAsState(target.outline, spec, label = "outline").value,
        outlineVariant = animateColorAsState(target.outlineVariant, spec, label = "outlineV").value,
    )
}

@Composable
fun AuraFlowTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val target = if (darkTheme) AuraDarkColorScheme else AuraLightColorScheme
    val initialDark = remember { darkTheme }
    var hasSwitched by remember { mutableStateOf(false) }
    if (darkTheme != initialDark) hasSwitched = true
    val scheme = if (hasSwitched) animateColorScheme(target) else target
    val extras = if (darkTheme) {
        AuraExtraColors(
            isDark = true,
            textTertiary = AuraTextTertiary,
            cardBg = scheme.surfaceContainer,
            elevatedCardBg = scheme.surfaceContainerHigh,
            accentBlue = AuraBlue,
        )
    } else {
        AuraExtraColors(
            isDark = false,
            textTertiary = AuraLightInkTertiary,
            cardBg = scheme.surfaceContainer,
            elevatedCardBg = scheme.surfaceContainerHigh,
            accentBlue = AuraBlue,
        )
    }
    CompositionLocalProvider(LocalAuraExtraColors provides extras) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AuraTypography,
            shapes = AuraShapes,
            content = content,
        )
    }
}
