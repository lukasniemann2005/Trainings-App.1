package com.trainingsapp.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// === ORANGE TÖNE (Primary - Energie, Motivation) ===
val OrangePrimary = Color(0xFFFF6B35)
val OrangeLight = Color(0xFFFF8C61)
val OrangeLighter = Color(0xFFFFB983)
val OrangeDark = Color(0xFFE55A2B)
val OrangeDarker = Color(0xFFCC4A1F)
val OrangeContainer = Color(0xFFFFDBCF)

// === VIOLETT/LILA TÖNE (Secondary - Premium, Kreativität) ===
val VioletPrimary = Color(0xFF9B5DE5)
val VioletLight = Color(0xFFB983F0)
val VioletLighter = Color(0xFFD4B5F7)
val VioletDark = Color(0xFF7B3FB8)
val VioletDarker = Color(0xFF6A2FA0)
val VioletContainer = Color(0xFFE8D5FF)

// === DARK MODE BACKGROUNDS (OLED-freundlich, pure Schwarz) ===
val DarkBackground = Color(0xFF000000)      // Pure Schwarz (OLED)
val DarkSurface = Color(0xFF0A0A0A)         // Sehr dunkles Grau
val DarkSurfaceVariant = Color(0xFF141414)  // Dunkles Grau
val DarkSurfaceElevated = Color(0xFF1E1E1E) // Elevated Surface
val DarkOnSurface = Color(0xFFE8E8F0)
val DarkOnSurfaceVariant = Color(0xFFB8B8C8)

// === GRADIENTS für Tiefe (mittels Brush.linearGradient) ===
val OrangeGradient = Brush.linearGradient(
    colors = listOf(OrangePrimary, OrangeDark),
    start = Offset(0f, 0f),
    end = Offset(1000f, 1000f)
)

val VioletGradient = Brush.linearGradient(
    colors = listOf(VioletPrimary, VioletDark),
    start = Offset(0f, 0f),
    end = Offset(1000f, 1000f)
)

val BackgroundGradient = Brush.linearGradient(
    colors = listOf(DarkBackground, DarkSurface, DarkSurfaceVariant),
    start = Offset(0f, 0f),
    end = Offset(0f, 2000f)
)

val CardGradient = Brush.linearGradient(
    colors = listOf(DarkSurface, DarkSurfaceVariant),
    start = Offset(0f, 0f),
    end = Offset(1000f, 1000f)
)

// === ACCENT FARBEN ===
val SuccessGreen = Color(0xFF4CAF50)
val WarningOrange = Color(0xFFFF9800)
val ErrorRed = Color(0xFFF44336)
val PRGold = Color(0xFFFFD700)

// === MUSKELGRUPPEN FARBEN (harmonisiert mit Orange/Lila Theme) ===
val MuscleBrust = Color(0xFFFF6B35)      // Orange
val MuscleRuecken = Color(0xFF9B5DE5)    // Violett
val MuscleBeine = Color(0xFFFF8C61)      // Helles Orange
val MuscleSchultern = Color(0xFFB983F0)  // Helles Lila
val MuscleArme = Color(0xFFE55A2B)       // Dunkles Orange
val MuscleBauch = Color(0xFF7B3FB8)      // Dunkles Violett
val MuscleWaden = Color(0xFFFFB983)      // Sehr helles Orange
