package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
    val isDark: Boolean
)

val LocalStudioColors = staticCompositionLocalOf {
    StudioExtendedColors(
        accentRed = StudioRed,
        accentPressed = StudioRedPressedLight,
        accentSoft = StudioRedSoftLight,
        hairline = LightHairline,
        chipFill = LightSurfaceVariant,
        cardFill = LightSurface,
        secondaryText = LightSecondaryText,
        success = LightSuccess,
        successSoft = LightSuccessSoft,
        warning = LightWarning,
        warningSoft = LightWarningSoft,
        isDark = false
    )
}

private val StudioLightColorScheme = lightColorScheme(
    primary = StudioRed,
    onPrimary = Color.White,
    primaryContainer = StudioRedSoftLight,
    onPrimaryContainer = StudioRedPressedLight,
    secondary = LightPrimaryText,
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
    error = StudioRed,
    onError = Color.White
)

private val StudioDarkColorScheme = darkColorScheme(
    primary = StudioRed,
    onPrimary = Color.White,
    primaryContainer = StudioRedSoftDark,
    onPrimaryContainer = Color(0xFFFF8A80),
    secondary = DarkPrimaryText,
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
    error = StudioRed,
    onError = Color.White
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MomentsClickerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme
    val extendedColors = if (darkTheme) {
        StudioExtendedColors(
            accentRed = StudioRed,
            accentPressed = StudioRedPressedDark,
            accentSoft = StudioRedSoftDark,
            hairline = DarkHairline,
            chipFill = DarkSurfaceVariant,
            cardFill = DarkSurface,
            secondaryText = DarkSecondaryText,
            success = DarkSuccess,
            successSoft = DarkSuccessSoft,
            warning = DarkWarning,
            warningSoft = DarkWarningSoft,
            isDark = true
        )
    } else {
        StudioExtendedColors(
            accentRed = StudioRed,
            accentPressed = StudioRedPressedLight,
            accentSoft = StudioRedSoftLight,
            hairline = LightHairline,
            chipFill = LightSurfaceVariant,
            cardFill = LightSurface,
            secondaryText = LightSecondaryText,
            success = LightSuccess,
            successSoft = LightSuccessSoft,
            warning = LightWarning,
            warningSoft = LightWarningSoft,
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
