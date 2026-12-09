// LifeHub AI — colori e tema scuro (blu notte, gradiente viola/azzurro). © Roberto Di Flumeri
package com.lifehub.ai.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lifehub.ai.dominio.AreaObiettivo
import com.lifehub.ai.dominio.AreaSuggerimento
import com.lifehub.ai.dominio.CategoriaImpegno
import com.lifehub.ai.dominio.CategoriaSpesa

object C {
    val Sfondo = Color(0xFF0A0F2C)
    val Sfondo2 = Color(0xFF0F1538)
    val Card = Color(0xFF151B45)
    val Card2 = Color(0xFF1C2457)
    val Bordo = Color(0x33818CF8)
    val Bordo2 = Color(0x66818CF8)
    val Testo = Color(0xFFEEF0FF)
    val Tenue = Color(0xFF9AA3D1)
    val Indaco = Color(0xFF6366F1)
    val Viola = Color(0xFF8B5CF6)
    val Ciano = Color(0xFF22D3EE)
    val Blu = Color(0xFF3B82F6)
    val Verde = Color(0xFF22C55E)
    val Arancio = Color(0xFFF59E0B)
    val Rosa = Color(0xFFEC4899)
    val Rosso = Color(0xFFEF4444)
    val Teal = Color(0xFF14B8A6)
    val Oro = Color(0xFFFDE68A)

    val Gradiente = Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED), Color(0xFF06B6D4)))
    val GradienteOrizz = Brush.horizontalGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED), Color(0xFF22D3EE)))
    val GradienteCard = Brush.linearGradient(listOf(Color(0xFF2B2A7A), Color(0xFF1B2160)))

    fun categoria(c: CategoriaImpegno) = when (c) {
        CategoriaImpegno.LAVORO -> Blu; CategoriaImpegno.PERSONALE -> Arancio; CategoriaImpegno.SALUTE -> Verde
        CategoriaImpegno.FAMIGLIA -> Rosa; CategoriaImpegno.STUDIO -> Viola; CategoriaImpegno.ALTRO -> Tenue
    }

    fun spesa(c: CategoriaSpesa) = when (c) {
        CategoriaSpesa.CASA -> Color(0xFF6366F1); CategoriaSpesa.SPESA -> Color(0xFF22C55E); CategoriaSpesa.BOLLETTE -> Color(0xFFF59E0B)
        CategoriaSpesa.TRASPORTI -> Color(0xFF3B82F6); CategoriaSpesa.SALUTE -> Color(0xFFEC4899); CategoriaSpesa.ABBONAMENTI -> Color(0xFFA855F7)
        CategoriaSpesa.RISTORANTI -> Color(0xFFF97316); CategoriaSpesa.SVAGO -> Color(0xFF06B6D4); CategoriaSpesa.SHOPPING -> Color(0xFFE11D48)
        CategoriaSpesa.ISTRUZIONE -> Color(0xFF14B8A6); CategoriaSpesa.ALTRO -> Color(0xFF94A3B8)
        CategoriaSpesa.STIPENDIO -> Color(0xFF22C55E); CategoriaSpesa.ENTRATE_EXTRA -> Color(0xFF4ADE80)
    }

    fun area(a: AreaObiettivo) = when (a) {
        AreaObiettivo.FINANZE -> Verde; AreaObiettivo.SALUTE -> Rosa; AreaObiettivo.CARRIERA -> Blu; AreaObiettivo.STUDIO -> Viola; AreaObiettivo.PERSONALE -> Arancio
    }

    fun suggerimento(a: AreaSuggerimento) = when (a) {
        AreaSuggerimento.FINANZE -> Verde; AreaSuggerimento.DOCUMENTI -> Arancio; AreaSuggerimento.ATTIVITA -> Blu; AreaSuggerimento.AGENDA -> Viola
        AreaSuggerimento.SALUTE -> Rosa; AreaSuggerimento.OBIETTIVI -> Teal; AreaSuggerimento.GENERALE -> Ciano
    }
}

@Composable
fun TemaLifeHub(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.Indaco, onPrimary = Color.White, secondary = C.Ciano, tertiary = C.Viola,
            background = C.Sfondo, surface = C.Card, surfaceVariant = C.Card2, onBackground = C.Testo, onSurface = C.Testo,
            onSurfaceVariant = C.Tenue, outline = C.Bordo2, error = C.Rosso,
            surfaceContainer = C.Card, surfaceContainerHigh = C.Card2, surfaceContainerHighest = C.Card2,
        ),
        typography = Typography(
            headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = C.Testo),
            headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = C.Testo),
            titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, color = C.Testo),
            titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.Testo),
            bodyLarge = TextStyle(fontSize = 15.sp, color = C.Testo),
            bodyMedium = TextStyle(fontSize = 14.sp, color = C.Testo),
            bodySmall = TextStyle(fontSize = 12.sp, color = C.Tenue),
            labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = C.Tenue),
        ),
        content = content,
    )
}
