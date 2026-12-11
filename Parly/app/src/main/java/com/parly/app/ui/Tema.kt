// Parly — colori e tema (dal logo: blu elettrico e arancio). © Roberto Di Flumeri
package com.parly.app.ui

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
    val Blu = Color(0xFF1E6BFF)
    val BluScuro = Color(0xFF0B3FB3)
    val BluNotte = Color(0xFF0A1A3F)
    val Celeste = Color(0xFFE8F1FF)
    val Arancio = Color(0xFFFF9F1C)
    val Sfondo = Color(0xFFF4F8FF)
    val Testo = Color(0xFF10213F)
    val TestoSoft = Color(0xFF5B6B88)
    val Verde = Color(0xFF16A970)
    val Rosso = Color(0xFFE5484D)
    val Bordo = Color(0xFFDCE6F7)
}

private val schema = lightColorScheme(
    primary = Colori.Blu,
    onPrimary = Color.White,
    primaryContainer = Colori.Celeste,
    onPrimaryContainer = Colori.BluScuro,
    secondary = Colori.Arancio,
    onSecondary = Color.White,
    background = Colori.Sfondo,
    onBackground = Colori.Testo,
    surface = Color.White,
    onSurface = Colori.Testo,
    surfaceVariant = Colori.Celeste,
    onSurfaceVariant = Colori.TestoSoft,
    outline = Colori.Bordo,
    error = Colori.Rosso,
)

private val tipografia = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
)

@Composable
fun TemaParly(contenuto: @Composable () -> Unit) {
    MaterialTheme(colorScheme = schema, typography = tipografia) {
        CompositionLocalProvider(LocalContentColor provides Colori.Testo, content = contenuto)
    }
}
