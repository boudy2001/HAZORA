package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val HazoraColorScheme = lightColorScheme(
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

    background = PureWhite,
    onBackground = DeepCharcoal,
    surface = PureWhite,
    onSurface = DeepCharcoal,
    surfaceVariant = CardTintWhite,
    onSurfaceVariant = MutedSlate,
    outline = BorderStrokePeach,
    outlineVariant = NeutralGrayBorder
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HazoraColorScheme,
        typography = Typography,
        content = content
    )
}
