package com.trainingsapp.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.LinearGradient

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

// === DARK MODE BACKGROUNDS (Premium Athletic Look) ===
val DarkBackground = Color(0xFF0D0D1A)
val DarkSurface = Color(0xFF1A1A2E)
val DarkSurfaceVariant = Color(0xFF16213E)
val DarkSurfaceElevated = Color(0xFF0F3460)
val DarkOnSurface = Color(0xFFE8E8F0)
val DarkOnSurfaceVariant = Color(0xFFB8B8C8)

// === GRADIENTS für Tiefe ===
val OrangeGradient = LinearGradient(
    colors = listOf(OrangePrimary, OrangeDark),
    start = androidx.compose.ui.geometry.Offset(0f, 0f),
    end = androidx.compose.ui.geometry.Offset(1000f, 1000f)
)

val VioletGradient = LinearGradient(
    colors = listOf(VioletPrimary, VioletDark),
    start = androidx.compose.ui.geometry.Offset(0f, 0f),
    end = androidx.compose.ui.geometry.Offset(1000f, 1000f)
)

val BackgroundGradient = LinearGradient(
    colors = listOf(DarkBackground, DarkSurface, DarkSurfaceVariant),
    start = androidx.compose.ui.geometry.Offset(0f, 0f),
    end = androidx.compose.ui.geometry.Offset(0f, 2000f)
)

val CardGradient = LinearGradient(
    colors = listOf(DarkSurface, DarkSurfaceVariant),
    start = androidx.compose.ui.geometry.Offset(0f, 0f),
    end = androidx.compose.ui.geometry.Offset(1000f, 1000f)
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
