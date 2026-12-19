package com.tapelog.app.core

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------
// TAPELOG · DARK PERFORMANCE
// Paleta centralizada. La app es solo modo oscuro.
// ---------------------------------------------------------------------------
val TapeBg = Color(0xFF080808)
val TapeSurface = Color(0xFF111111)
val TapeCard = Color(0xFF181818)
val TapeElevated = Color(0xFF222222)
val TapeSurfaceVariant = TapeElevated
val TapeOutline = Color(0xFF303030)
val TapeText = Color(0xFFFFFFFF)
val TapeTextSecondary = Color(0xFFB3B3B3)
val TapeTextMuted = TapeTextSecondary
val TapeDisabled = Color(0xFF777777)
val TapeYellow = Color(0xFFFFD400)
val TapeYellowSecondary = Color(0xFFE6BF00)
val TapeOnYellow = Color(0xFF080808)
val TapeGreen = Color(0xFF35D07F)
val TapeRed = Color(0xFFFF5A5A)
val TapeOrange = Color(0xFFFFA726)

// Tonos semánticos de baja intensidad para fondos y estados.
val TapeYellowSoft = Color(0x29FFD400)
val TapeGreenSoft = Color(0x2935D07F)
val TapeRedSoft = Color(0x29FF5A5A)
val TapeOrangeSoft = Color(0x29FFA726)
val TapeNeutralSoft = Color(0x14222222)
val TapeScrim = Color(0xCC000000)

private val TapeColorScheme = darkColorScheme(
    primary = TapeYellow,
    onPrimary = TapeOnYellow,
    primaryContainer = TapeYellowSoft,
    onPrimaryContainer = TapeYellow,
    inversePrimary = TapeYellow,
    secondary = TapeElevated,
    onSecondary = TapeText,
    secondaryContainer = TapeCard,
    onSecondaryContainer = TapeText,
    tertiary = TapeGreen,
    onTertiary = TapeBg,
    tertiaryContainer = TapeGreenSoft,
    onTertiaryContainer = TapeGreen,
    background = TapeBg,
    onBackground = TapeText,
    surface = TapeSurface,
    onSurface = TapeText,
    surfaceVariant = TapeElevated,
    onSurfaceVariant = TapeTextSecondary,
    surfaceTint = TapeYellow,
    surfaceContainerLowest = TapeBg,
    surfaceContainerLow = TapeSurface,
    surfaceContainer = TapeCard,
    surfaceContainerHigh = TapeElevated,
    surfaceContainerHighest = TapeElevated,
    inverseSurface = TapeText,
    inverseOnSurface = TapeBg,
    error = TapeRed,
    onError = TapeBg,
    errorContainer = TapeRedSoft,
    onErrorContainer = TapeRed,
    outline = TapeOutline,
    outlineVariant = TapeOutline,
    scrim = TapeScrim,
)

private val TapeFontFamily = FontFamily.SansSerif

/** Tipografía base: títulos firmes, cuerpo limpio y cifras tabulares destacadas. */
val TapeTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-1.4).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 38.sp, lineHeight = 42.sp, letterSpacing = (-1.0).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.6).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.1).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 19.sp, lineHeight = 25.sp, letterSpacing = (-0.1).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 21.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.4.sp,
    ),
)

val TapeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

/** Estilos semánticos reutilizables para no repetir tamaños por pantalla. */
object TapeType {
    val ScreenTitle = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp,
    )
    val HeroTitle = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.6).sp,
    )
    val SectionTitle = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 17.sp, lineHeight = 22.sp,
    )
    val CardTitle = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp, lineHeight = 20.sp,
    )
    val ItemTitle = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 19.sp,
    )
    val Body = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 21.sp,
    )
    val BodyStrong = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Medium,
        fontSize = 14.sp, lineHeight = 20.sp,
    )
    val Caption = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 18.sp,
    )
    val CaptionStrong = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, lineHeight = 17.sp,
    )
    val Overline = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.9.sp,
    )
    val Label = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp,
    )
    val Button = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp,
    )
    val Chip = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp, lineHeight = 16.sp,
    )
    val MetricLarge = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 38.sp, lineHeight = 42.sp, letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum",
    )
    val Metric = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum",
    )
    val MetricSmall = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 18.sp, lineHeight = 22.sp, letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum",
    )
    val Timer = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 54.sp, lineHeight = 58.sp, letterSpacing = (-1.6).sp,
        fontFeatureSettings = "tnum",
    )
    val RestTimer = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Bold,
        fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
    )
    val Numeric = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 19.sp, fontFeatureSettings = "tnum",
    )
    val NumericSmall = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum",
    )
    val Input = TextStyle(
        fontFamily = TapeFontFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp, fontFeatureSettings = "tnum",
    )
}

/** Ritmo vertical/horizontal y radios compartidos. */
object TapeSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val screenH = 16.dp
    val screenBottom = 28.dp
}

object TapeRadius {
    val sm = 10.dp
    val md = 14.dp
    val lg = 18.dp
    val xl = 24.dp
    val pill = 100.dp
}

object TapeSize {
    val touch = 48.dp
    val control = 52.dp
    val iconSm = 16.dp
    val icon = 20.dp
    val iconLg = 24.dp
    val topBar = 60.dp
}

@Composable
fun TapeLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TapeColorScheme,
        typography = TapeTypography,
        shapes = TapeShapes,
        content = content,
    )
}

// Compatibilidad: estilo base con cifras tabulares (tnum) para pesos y deltas.
val tabularBody: TextStyle
    get() = TextStyle(fontFeatureSettings = "tnum")
