package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val HazoraLightColorScheme = lightColorScheme(
    primary = CrimsonRed,
    onPrimary = PureWhite,
    primaryContainer = LightCrimsonRed,
    onPrimaryContainer = DarkCrimsonRed,
    secondary = BlazeOrange,
    onSecondary = PureWhite,
    secondaryContainer = LightBlazeOrange,
    onSecondaryContainer = DarkBlazeOrange,
    tertiary = EmeraldGreen,
    onTertiary = PureWhite,
    tertiaryContainer = LightEmeraldGreen,
    onTertiaryContainer = DarkEmeraldGreen,
    background = AlabasterBg,
    onBackground = DeepCharcoal,
    surface = PureWhite,
    onSurface = DeepCharcoal,
    surfaceVariant = CardTintWhite,
    onSurfaceVariant = MutedSlate,
    outline = BorderStrokePeach,
    outlineVariant = NeutralGrayBorder
)

private val HazoraDarkColorScheme = darkColorScheme(
    primary = DarkModeCrimson,
    onPrimary = DarkSlateBg,
    primaryContainer = DarkModeCrimsonContainer,
    onPrimaryContainer = PureWhite,
    secondary = DarkModeOrange,
    onSecondary = DarkSlateBg,
    secondaryContainer = DarkModeOrangeContainer,
    onSecondaryContainer = PureWhite,
    tertiary = DarkModeEmerald,
    onTertiary = DarkSlateBg,
    tertiaryContainer = DarkModeEmeraldContainer,
    onTertiaryContainer = PureWhite,
    background = DarkSlateBg,
    onBackground = DarkOnSurface,
    surface = DarkCharcoalSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkBorderHairline,
    outlineVariant = DarkSurfaceElevated
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = if (darkTheme) HazoraDarkColorScheme else HazoraLightColorScheme,
            typography = hazoraTypography(isArabic = isArabic),
            content = content
        )
    }
}
