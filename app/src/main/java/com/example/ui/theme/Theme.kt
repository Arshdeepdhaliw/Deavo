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

private val MadadgarLightColorScheme = lightColorScheme(
    primary = SaffronPrimary,
    onPrimary = Color.White,
    primaryContainer = SaffronContainerLight,
    onPrimaryContainer = SaffronOnContainerLight,
    secondary = IndigoTrust,
    onSecondary = Color.White,
    secondaryContainer = IndigoContainerLight,
    onSecondaryContainer = IndigoOnContainerLight,
    tertiary = EmeraldVerified,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = EmeraldOnContainerLight,
    background = WarmIvory,
    onBackground = InkDark,
    surface = WarmSurfaceCard,
    onSurface = InkDark,
    surfaceVariant = WarmSurfaceLow,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = WarmSurfaceLow,
    surfaceContainer = WarmSurfaceCard,
    surfaceContainerHigh = WarmSurfaceHigh,
    outline = OutlineWarm,
    error = CrimsonError,
    errorContainer = CrimsonContainer,
    onError = Color.White
)

private val MadadgarDarkColorScheme = darkColorScheme(
    primary = SaffronBright,
    onPrimary = Color(0xFF3E1400),
    primaryContainer = SaffronContainerDark,
    onPrimaryContainer = SaffronOnContainerDark,
    secondary = IndigoContainerLight,
    onSecondary = IndigoTrust,
    secondaryContainer = IndigoContainerDark,
    onSecondaryContainer = IndigoOnContainerDark,
    tertiary = Color(0xFF62DBA6),
    onTertiary = Color(0xFF003824),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = EmeraldOnContainerDark,
    background = ObsidianBg,
    onBackground = InkLight,
    surface = ObsidianSurface,
    onSurface = InkLight,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = InkLightMuted,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = OutlineDark,
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onError = Color(0xFF690005)
)

val MadadgarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MadadgarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MadadgarDarkColorScheme else MadadgarLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MadadgarTypography,
        shapes = MadadgarShapes,
        content = content
    )
}
