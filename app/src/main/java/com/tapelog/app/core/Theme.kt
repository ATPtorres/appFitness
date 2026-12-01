package com.tapelog.app.core

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

// Paleta sobria de alto contraste: fondo casi negro, acentos amarillo/azul.
val TapeBg = Color(0xFF0D0D0D)
val TapeSurface = Color(0xFF141414)
val TapeSurfaceVariant = Color(0xFF1E1E1E)
val TapeOutline = Color(0xFF333333)
val TapeText = Color(0xFFF2F2F2)
val TapeTextMuted = Color(0xFFB8B8B8)
val TapeBlue = Color(0xFF2979FF)
val TapeYellow = Color(0xFFFFF024)
val TapeGreen = Color(0xFF37D67A)
val TapeRed = Color(0xFFFF5A5A)

private val TapeColorScheme = darkColorScheme(
    background = TapeBg,
    surface = TapeSurface,
    surfaceVariant = TapeSurfaceVariant,
    onBackground = TapeText,
    onSurface = TapeText,
    onSurfaceVariant = TapeTextMuted,
    primary = TapeBlue,
    onPrimary = Color.White,
    secondary = TapeYellow,
    onSecondary = Color(0xFF1A1A1A),
    outline = TapeOutline,
    error = TapeRed,
)

@Composable
fun TapeLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TapeColorScheme, content = content)
}

// Tipografía con cifras tabulares (tnum) para pesos, porcentajes y deltas.
val tabularBody: TextStyle
    get() = TextStyle(fontFeatureSettings = "tnum")
