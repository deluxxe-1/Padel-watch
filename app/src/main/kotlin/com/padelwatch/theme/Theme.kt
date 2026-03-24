package com.padelwatch.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Typography

// Core Colors - Neon & Pitch Dark
val PadelGreen = Color(0xFF00FFCC)     // More vibrant cyan-green
val PadelPurple = Color(0xFFB066FF)    // Bright energetic purple
val PadelGold = Color(0xFFFFB800)      // Premium gold matching trophy/awards
val PadelRed = Color(0xFFFF4D4D)       // Alert/Tiebreak

val DarkBackground = Color(0xFF000000) // Pitch black for AMOLED
val DarkSurface = Color(0xFF0A0B10)    // Very dark blue tint
val DarkSurfaceVariant = Color(0xFF161824)

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFA0A5C0)
val TextMuted = Color(0xFF5A607D)

// Dynamic Gradients
val TeamAGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF00FFCC), Color(0xFF00B3FF))
)
val TeamBGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFB066FF), Color(0xFFFF66B2))
)

// Padel Custom Typography (scaled down for elegance)
val PadelTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Black,
        fontSize = 42.sp,
        letterSpacing = (-1.0).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        letterSpacing = 0.5.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 9.sp,
        letterSpacing = 0.5.sp
    )
)

// Custom Color Scheme for Wear Compose Material 3
val PadelColorScheme = ColorScheme(
    primary = PadelGreen,
    primaryContainer = DarkSurfaceVariant,
    onPrimary = Color.Black,
    onPrimaryContainer = PadelGreen,
    secondary = PadelPurple,
    secondaryContainer = DarkSurfaceVariant,
    onSecondary = Color.White,
    onSecondaryContainer = PadelPurple,
    background = DarkBackground,
    onBackground = TextPrimary,
    error = PadelRed
)

@Composable
fun PadelWatchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PadelColorScheme,
        typography = PadelTypography,
        content = content
    )
}
