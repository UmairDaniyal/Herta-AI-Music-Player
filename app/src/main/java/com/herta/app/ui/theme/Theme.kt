package com.herta.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ── Herta / Honkai Star Rail Palette ──────────────────────────────────────
// Deep space navy-purple backgrounds, icy lavender accents, gold highlights
val DeepSpace       = Color(0xFF0A0814)   // near-black background
val SpaceNavy       = Color(0xFF0F0D1F)   // card bg
val MidnightPurple  = Color(0xFF1A1535)   // surface
val DuskPurple      = Color(0xFF2D2558)   // surfaceVariant
val RoyalPurple     = Color(0xFF4A3A8A)   // primary container
val VioletGlow      = Color(0xFF7B5EA7)   // secondary
val LavenderMist    = Color(0xFFB39DDB)   // primary (text/icons on dark)
val IcyBlue         = Color(0xFFADD8FF)   // accent / highlights
val StarWhite       = Color(0xFFF0ECFF)   // on-primary text
val GoldAccent      = Color(0xFFFFD580)   // Herta's gold trim
val RoseAura        = Color(0xFFE88FBF)   // subtle pink accent
val DimPurple       = Color(0xFF3B3060)   // dividers / borders

private val HertaColorScheme = darkColorScheme(
    primary              = LavenderMist,
    onPrimary            = DeepSpace,
    primaryContainer     = RoyalPurple,
    onPrimaryContainer   = StarWhite,
    secondary            = VioletGlow,
    onSecondary          = StarWhite,
    secondaryContainer   = DuskPurple,
    onSecondaryContainer = LavenderMist,
    tertiary             = GoldAccent,
    onTertiary           = DeepSpace,
    background           = DeepSpace,
    onBackground         = StarWhite,
    surface              = SpaceNavy,
    onSurface            = StarWhite,
    surfaceVariant       = MidnightPurple,
    onSurfaceVariant     = LavenderMist,
    outline              = DimPurple,
    error                = Color(0xFFFF6B9D),
)

@Composable
fun HertaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HertaColorScheme,
        typography  = HertaTypography,
        content     = content
    )
}

val HertaTypography = androidx.compose.material3.Typography(
    displayLarge  = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 57.sp, color = StarWhite),
    displayMedium = TextStyle(fontWeight = FontWeight.Bold,      fontSize = 45.sp, color = StarWhite),
    titleLarge    = TextStyle(fontWeight = FontWeight.SemiBold,  fontSize = 22.sp, color = StarWhite),
    titleMedium   = TextStyle(fontWeight = FontWeight.Medium,    fontSize = 16.sp, color = StarWhite),
    titleSmall    = TextStyle(fontWeight = FontWeight.Medium,    fontSize = 14.sp, color = LavenderMist),
    bodyLarge     = TextStyle(fontWeight = FontWeight.Normal,    fontSize = 16.sp, color = StarWhite),
    bodyMedium    = TextStyle(fontWeight = FontWeight.Normal,    fontSize = 14.sp, color = LavenderMist),
    bodySmall     = TextStyle(fontWeight = FontWeight.Normal,    fontSize = 12.sp, color = VioletGlow),
    labelLarge    = TextStyle(fontWeight = FontWeight.Medium,    fontSize = 14.sp, color = LavenderMist),
)
