// CookForge — colori e tema, presi dal logo: arancio "Cook", blu "Forge", verde della cornice di scansione. © Roberto Di Flumeri
package com.cookforge.app.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Colori {
    val Arancio = Color(0xFFF97316)
    val ArancioChiaro = Color(0xFFFFEDD5)
    val Blu = Color(0xFF1E3A8A)
    val BluChiaro = Color(0xFFE0E7FF)
    val Verde = Color(0xFF22A447)
    val VerdeChiaro = Color(0xFFDCFCE7)
    val Viola = Color(0xFF7C3AED)
    val ViolaChiaro = Color(0xFFEDE9FE)
    val Sfondo = Color(0xFFFFF8F1)
    val Testo = Color(0xFF1C1917)
    val TestoSoft = Color(0xFF6B625A)
    val Bordo = Color(0xFFF1E4D6)
    val Rosso = Color(0xFFE5484D)
}

private val schema = lightColorScheme(
    primary = Colori.Arancio,
    onPrimary = Color.White,
    primaryContainer = Colori.ArancioChiaro,
    onPrimaryContainer = Color(0xFF7C2D12),
    secondary = Colori.Blu,
    onSecondary = Color.White,
    secondaryContainer = Colori.BluChiaro,
    onSecondaryContainer = Colori.Blu,
    tertiary = Colori.Verde,
    background = Colori.Sfondo,
    onBackground = Colori.Testo,
    surface = Color.White,
    onSurface = Colori.Testo,
    surfaceVariant = Color(0xFFFBF1E6),
    onSurfaceVariant = Colori.TestoSoft,
    surfaceContainer = Color.White,
    outline = Colori.Bordo,
    error = Colori.Rosso,
)

private val tipografia = Typography(
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold),
    headlineMedium = TextStyle(fontSize = 23.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
)

@Composable
fun TemaCookForge(contenuto: @Composable () -> Unit) {
    MaterialTheme(colorScheme = schema, typography = tipografia) {
        CompositionLocalProvider(LocalContentColor provides Colori.Testo, content = contenuto)
    }
}
