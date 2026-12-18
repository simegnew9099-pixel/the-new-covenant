package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppLanguage

private val CovenantLightColorScheme = lightColorScheme(
    primary = CovenantNavy,
    onPrimary = Color.White,
    primaryContainer = CovenantNavyContainer,
    onPrimaryContainer = CovenantNavy,
    secondary = BurnishedGold,
    onSecondary = Color.White,
    secondaryContainer = BurnishedGoldContainer,
    onSecondaryContainer = Color(0xFF4A3508),
    tertiary = SageSuccess,
    onTertiary = Color.White,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = Color(0xFF133A2C),
    background = SanctuaryIvory,
    onBackground = SlateText,
    surface = SanctuarySurface,
    onSurface = SlateText,
    surfaceVariant = SanctuarySurfaceLow,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLow = SanctuarySurfaceLow,
    surfaceContainerHigh = SanctuarySurfaceHigh,
    outline = WarmOutline,
    outlineVariant = Color(0xFFEAE4D8),
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFF410E0B)
)

private val CovenantDarkColorScheme = darkColorScheme(
    primary = LuminousNavy,
    onPrimary = Color(0xFF0A2142),
    primaryContainer = LuminousNavyContainer,
    onPrimaryContainer = Color(0xFFDCE8FA),
    secondary = LuminousGold,
    onSecondary = Color(0xFF332506),
    secondaryContainer = LuminousGoldContainer,
    onSecondaryContainer = Color(0xFFF8E6B8),
    tertiary = Color(0xFF7FD1AE),
    onTertiary = Color(0xFF083827),
    tertiaryContainer = Color(0xFF194B38),
    onTertiaryContainer = Color(0xFFC8F5E0),
    background = MidnightNavyBg,
    onBackground = CreamText,
    surface = MidnightSurface,
    onSurface = CreamText,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = CreamMuted,
    surfaceContainerLow = MidnightSurface,
    surfaceContainerHigh = MidnightSurfaceHigh,
    outline = MidnightOutline,
    outlineVariant = Color(0xFF283244),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

val CovenantShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TheNewCovenantTheme(
    language: AppLanguage = AppLanguage.EN,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CovenantDarkColorScheme else CovenantLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = covenantTypography(language),
        shapes = CovenantShapes,
        content = content
    )
}
