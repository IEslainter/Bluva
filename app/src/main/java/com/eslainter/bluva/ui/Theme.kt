package com.eslainter.bluva.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont

val bg = Color(0xFF10151E)
val panel = Color(0xFF1A2330)
val panel2 = Color(0xFF222E3D)
val accent = Color(0xFF83BDF2)
val textMain = Color(0xFFE8F0F8)

val palette = listOf(
    0xFF202020.toInt(),
    0xFF2585D1.toInt(),
    0xFFE34D59.toInt(),
    0xFF42A875.toInt(),
    0xFFFFB347.toInt(),
    0xFF9B72CF.toInt(),
    0xFFFFFFFF.toInt(),
    0xFF7A4D36.toInt(),
    0xFFEC83B5.toInt(),
    0xFF55C8C2.toInt()
)

// Fredoka is loaded from Google Fonts; Compose keeps a system fallback if the
// downloadable font provider is unavailable on a device.
val bluvaFontFamily = FontFamily(
    Font(googleFont = GoogleFont("Fredoka"), weight = FontWeight.Normal),
    Font(googleFont = GoogleFont("Fredoka"), weight = FontWeight.Medium),
    Font(googleFont = GoogleFont("Fredoka"), weight = FontWeight.SemiBold),
    Font(googleFont = GoogleFont("Fredoka"), weight = FontWeight.Bold)
)
val bluvaTypography = Typography(defaultFontFamily = bluvaFontFamily)
