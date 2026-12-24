package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FlixoraDarkColorScheme = darkColorScheme(
    primary = FlixoraPurple,
    onPrimary = FlixoraTextPrimary,
    primaryContainer = FlixoraViolet,
    onPrimaryContainer = FlixoraLavender,
    secondary = FlixoraCyan,
    onSecondary = FlixoraBgDeep,
    secondaryContainer = ColorTokens.CyanContainer,
    onSecondaryContainer = FlixoraCyanLight,
    tertiary = FlixoraLavender,
    onTertiary = FlixoraBgDeep,
    background = FlixoraBg,
    onBackground = FlixoraTextPrimary,
    surface = FlixoraNavy,
    onSurface = FlixoraTextPrimary,
    surfaceVariant = FlixoraSurfaceElevated,
    onSurfaceVariant = FlixoraTextSecondary,
    outline = FlixoraBorder,
    outlineVariant = FlixoraBorderSubtle,
    error = FlixoraError,
    onError = FlixoraBgDeep
)

private object ColorTokens {
    val CyanContainer = androidx.compose.ui.graphics.Color(0xFF0E3A4A)
}

val FlixoraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FlixoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FlixoraDarkColorScheme,
        typography = FlixoraTypography,
        shapes = FlixoraShapes,
        content = content
    )
}
