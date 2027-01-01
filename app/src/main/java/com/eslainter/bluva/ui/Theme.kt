package com.eslainter.bluva.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import com.eslainter.bluva.R

var bg by mutableStateOf(Color(0xFF10151E))
    private set
var panel by mutableStateOf(Color(0xFF1A2330))
    private set
var panel2 by mutableStateOf(Color(0xFF222E3D))
    private set
var accent by mutableStateOf(Color(0xFF83BDF2))
    private set
var textMain by mutableStateOf(Color(0xFFE8F0F8))
    private set

val palette = listOf(
    0xFF202020.toInt(), 0xFF2585D1.toInt(), 0xFFE34D59.toInt(),
    0xFF42A875.toInt(), 0xFFFFB347.toInt(), 0xFF9B72CF.toInt(),
    0xFFFFFFFF.toInt(), 0xFF7A4D36.toInt(), 0xFFEC83B5.toInt(),
    0xFF55C8C2.toInt()
)

val interfaceAccents = linkedMapOf(
    "Azul" to Color(0xFF83BDF2),
    "Lavanda" to Color(0xFFB69AE8),
    "Menta" to Color(0xFF78CDB5),
    "Coral" to Color(0xFFFF927D),
    "Rosa" to Color(0xFFE98DB8),
    "Ámbar" to Color(0xFFE8B768)
)

fun applyBluvaAppearance(mode: String, accentName: String) {
    val light = when (mode) {
        "Claro" -> true
        "Sistema" -> false
        else -> false
    }
    accent = interfaceAccents[accentName] ?: runCatching {
        val hex = if (accentName.startsWith("#")) accentName else "#$accentName"
        Color(android.graphics.Color.parseColor(hex))
    }.getOrElse { interfaceAccents.getValue("Azul") }
    if (light) {
        bg = Color(0xFFF2F4F7)
        panel = Color(0xFFFFFFFF)
        panel2 = Color(0xFFE4E9EF)
        textMain = Color(0xFF202936)
    } else {
        bg = Color(0xFF10151E)
        panel = Color(0xFF1A2330)
        panel2 = Color(0xFF222E3D)
        textMain = Color(0xFFE8F0F8)
    }
}

private val fredokaProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)
private val fredoka = GoogleFont("Fredoka")

val bluvaFontFamily = FontFamily(
    Font(googleFont = fredoka, fontProvider = fredokaProvider, weight = FontWeight.Normal),
    Font(googleFont = fredoka, fontProvider = fredokaProvider, weight = FontWeight.Medium),
    Font(googleFont = fredoka, fontProvider = fredokaProvider, weight = FontWeight.SemiBold),
    Font(googleFont = fredoka, fontProvider = fredokaProvider, weight = FontWeight.Bold)
)

private fun TextStyle.withBluvaFont() = copy(fontFamily = bluvaFontFamily)
private val baseTypography = Typography()
val bluvaTypography = baseTypography.copy(
    displayLarge = baseTypography.displayLarge.withBluvaFont(),
    displayMedium = baseTypography.displayMedium.withBluvaFont(),
    displaySmall = baseTypography.displaySmall.withBluvaFont(),
    headlineLarge = baseTypography.headlineLarge.withBluvaFont(),
    headlineMedium = baseTypography.headlineMedium.withBluvaFont(),
    headlineSmall = baseTypography.headlineSmall.withBluvaFont(),
    titleLarge = baseTypography.titleLarge.withBluvaFont(),
    titleMedium = baseTypography.titleMedium.withBluvaFont(),
    titleSmall = baseTypography.titleSmall.withBluvaFont(),
    bodyLarge = baseTypography.bodyLarge.withBluvaFont(),
    bodyMedium = baseTypography.bodyMedium.withBluvaFont(),
    bodySmall = baseTypography.bodySmall.withBluvaFont(),
    labelLarge = baseTypography.labelLarge.withBluvaFont(),
    labelMedium = baseTypography.labelMedium.withBluvaFont(),
    labelSmall = baseTypography.labelSmall.withBluvaFont()
)
