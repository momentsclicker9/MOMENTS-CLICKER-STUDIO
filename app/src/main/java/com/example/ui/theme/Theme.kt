package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class StudioExtendedColors(
    val accentRed: Color,
    val accentGlow: Color,
    val accentPressed: Color,
    val accentSoft: Color,
    val hairline: Color,
    val chipFill: Color,
    val cardFill: Color,
    val secondaryText: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val isDark: Boolean
)

val LocalStudioColors = staticCompositionLocalOf {
    StudioExtendedColors(
        accentRed = CyberPurple,
        accentGlow = CyberPurpleBright,
        accentPressed = CyberPurplePressedDark,
        accentSoft = CyberPurpleSoftDark,
        hairline = DarkHairline,
        chipFill = DarkSurfaceVariant,
        cardFill = DarkSurface,
        secondaryText = DarkSecondaryText,
        success = DarkSuccess,
        successSoft = DarkSuccessSoft,
        warning = DarkWarning,
        warningSoft = DarkWarningSoft,
        danger = DarkDanger,
        dangerSoft = DarkDangerSoft,
        isDark = true
    )
}

private val StudioLightColorScheme = lightColorScheme(
    primary = CyberPurpleDeep,
    onPrimary = Color.White,
    primaryContainer = CyberPurpleSoftLight,
    onPrimaryContainer = CyberPurplePressedLight,
    secondary = CyberPurple,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightPrimaryText,
    tertiary = LightSuccess,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightBackground,
    onSurface = LightPrimaryText,
    surfaceVariant = LightSurface,
    onSurfaceVariant = LightSecondaryText,
    surfaceContainerLowest = LightBackground,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceVariant,
    outline = LightHairline,
    outlineVariant = LightHairline,
    error = LightDanger,
    onError = Color.White
)

private val StudioDarkColorScheme = darkColorScheme(
    primary = CyberPurple,
    onPrimary = Color.White,
    primaryContainer = CyberPurpleSoftDark,
    onPrimaryContainer = CyberPurpleBright,
    secondary = CyberPurpleBright,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkPrimaryText,
    tertiary = DarkSuccess,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkBackground,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkSecondaryText,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    outline = DarkHairline,
    outlineVariant = DarkHairline,
    error = DarkDanger,
    onError = Color.White
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun MomentsClickerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme
    val extendedColors = if (darkTheme) {
        StudioExtendedColors(
            accentRed = CyberPurple,
            accentGlow = CyberPurpleBright,
            accentPressed = CyberPurplePressedDark,
            accentSoft = CyberPurpleSoftDark,
            hairline = DarkHairline,
            chipFill = DarkSurfaceVariant,
            cardFill = DarkSurface,
            secondaryText = DarkSecondaryText,
            success = DarkSuccess,
            successSoft = DarkSuccessSoft,
            warning = DarkWarning,
            warningSoft = DarkWarningSoft,
            danger = DarkDanger,
            dangerSoft = DarkDangerSoft,
            isDark = true
        )
    } else {
        StudioExtendedColors(
            accentRed = CyberPurpleDeep,
            accentGlow = CyberPurple,
            accentPressed = CyberPurplePressedLight,
            accentSoft = CyberPurpleSoftLight,
            hairline = LightHairline,
            chipFill = LightSurfaceVariant,
            cardFill = LightSurface,
            secondaryText = LightSecondaryText,
            success = LightSuccess,
            successSoft = LightSuccessSoft,
            warning = LightWarning,
            warningSoft = LightWarningSoft,
            danger = LightDanger,
            dangerSoft = LightDangerSoft,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalStudioColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudioTypography,
            shapes = StudioShapes,
            content = content
        )
    }
}

object StudioTheme {
    val colors: StudioExtendedColors
        @Composable
        get() = LocalStudioColors.current
}
