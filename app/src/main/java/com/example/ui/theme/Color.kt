package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

val RedGeprek = Color(0xFFD32F2F)
val YellowSigma = Color(0xFFFFC107)
val GreenSuccess = Color(0xFF4CAF50)

// Static colors for Light Theme
val StaticBackgroundLight = Color(0xFFFAFAFA)
val StaticSurfaceWhite = Color(0xFFFFFFFF)
val StaticTextPrimary = Color(0xFF212121)
val StaticTextSecondary = Color(0xFF757575)

// Static colors for Dark Theme
val RedDark = Color(0xFF8B0000)
val DarkBackground = Color(0xFF121212)
val DarkSurface = Color(0xFF1E1E1E)

// Dynamic theme-aware properties
val BackgroundLight: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == DarkBackground) DarkBackground else StaticBackgroundLight

val SurfaceWhite: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == DarkBackground) DarkSurface else StaticSurfaceWhite

val TextPrimary: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == DarkBackground) Color.White else StaticTextPrimary

val TextSecondary: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == DarkBackground) Color(0xFFB0B0B0) else StaticTextSecondary
