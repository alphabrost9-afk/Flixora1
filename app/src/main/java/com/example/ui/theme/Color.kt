package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Obsidian & Midnight Navy Palette
val FlixoraBg = Color(0xFF070714)
val FlixoraBgDeep = Color(0xFF04040C)
val FlixoraNavy = Color(0xFF0D0E1F)
val FlixoraSurface = Color(0xFF13152B)
val FlixoraSurfaceElevated = Color(0xFF1B1E3B)
val FlixoraSurfaceGlass = Color(0xCC13152B)
val FlixoraBorder = Color(0xFF282B52)
val FlixoraBorderSubtle = Color(0x338B5CF6)

// Vibrant Brand Accents (Purple, Violet, Cyan)
val FlixoraPurple = Color(0xFF8B5CF6)
val FlixoraPurpleLight = Color(0xFFA78BFA)
val FlixoraViolet = Color(0xFF6D28D9)
val FlixoraCyan = Color(0xFF06B6D4)
val FlixoraCyanLight = Color(0xFF22D3EE)
val FlixoraLavender = Color(0xFFC4B5FD)

// Text & Semantic Colors
val FlixoraTextPrimary = Color(0xFFF5F6FC)
val FlixoraTextSecondary = Color(0xFFA5ABCF)
val FlixoraTextMuted = Color(0xFF6E7599)
val FlixoraSuccess = Color(0xFF34D399)
val FlixoraWarning = Color(0xFFFBBF24)
val FlixoraError = Color(0xFFFB7185)
val FlixoraHeart = Color(0xFFF43F5E)

// Signature Brand Gradients
val FlixoraBrandGradient = Brush.linearGradient(
    colors = listOf(FlixoraPurple, FlixoraViolet, FlixoraCyan)
)

val FlixoraButtonGradient = Brush.horizontalGradient(
    colors = listOf(FlixoraViolet, FlixoraPurple, FlixoraCyan)
)

val FlixoraAccentGlow = Brush.radialGradient(
    colors = listOf(Color(0x408B5CF6), Color(0x1806B6D4), Color.Transparent)
)

val FlixoraScrimBottom = Brush.verticalGradient(
    colors = listOf(
        Color.Transparent,
        Color(0xAA070714),
        FlixoraBg
    )
)

val FlixoraScrimTop = Brush.verticalGradient(
    colors = listOf(
        Color(0xCC070714),
        Color(0x33070714),
        Color.Transparent
    )
)

val FlixoraCardGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1A1D3D),
        Color(0xFF0F1124)
    )
)
