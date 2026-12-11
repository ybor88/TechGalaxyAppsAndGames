// Parly — componenti grafici condivisi. © Roberto Di Flumeri
package com.parly.app.ui.componenti

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parly.app.ui.Colori

@Composable
fun Scheda(
    modifier: Modifier = Modifier,
    colore: Color = Color.White,
    padding: Dp = 16.dp,
    contenuto: @Composable () -> Unit,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colore),
        border = if (colore == Color.White) BorderStroke(1.dp, Colori.Bordo) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) { Box(Modifier.padding(padding)) { contenuto() } }
}

/** Anello di avanzamento verso l'obiettivo del giorno. */
@Composable
fun Anello(avanzamento: Float, dimensione: Dp, spessore: Dp, colore: Color, fondo: Color, centro: @Composable () -> Unit) {
    Box(Modifier.size(dimensione), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(dimensione)) {
            val s = spessore.toPx()
            drawArc(fondo, -90f, 360f, false, style = Stroke(s, cap = StrokeCap.Round),
                topLeft = androidx.compose.ui.geometry.Offset(s / 2, s / 2),
                size = androidx.compose.ui.geometry.Size(size.width - s, size.height - s))
            if (avanzamento > 0f) {
                drawArc(colore, -90f, 360f * avanzamento, false, style = Stroke(s, cap = StrokeCap.Round),
                    topLeft = androidx.compose.ui.geometry.Offset(s / 2, s / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - s, size.height - s))
            }
        }
        centro()
    }
}

@Composable
fun Etichetta(testo: String, colore: Color = Colori.Celeste, coloreTesto: Color = Colori.BluScuro) {
    Text(
        testo,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(colore).padding(horizontal = 10.dp, vertical = 4.dp),
        color = coloreTesto, fontSize = 12.sp, fontWeight = FontWeight.Bold,
    )
}

@Composable
fun TitoloSezione(testo: String, modifier: Modifier = Modifier) {
    Text(testo, style = MaterialTheme.typography.titleLarge, modifier = modifier.padding(top = 8.dp, bottom = 10.dp))
}

/** Barre dei minuti degli ultimi 7 giorni. */
@Composable
fun GraficoSettimana(valori: List<Pair<String, Int>>, obiettivo: Int) {
    val massimo = maxOf(obiettivo, valori.maxOfOrNull { it.second } ?: 0, 1)
    Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        valori.forEach { (giorno, minuti) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(if (minuti > 0) "$minuti" else "", fontSize = 11.sp, color = Colori.TestoSoft)
                Spacer(Modifier.height(4.dp))
                val h = (80f * minuti / massimo).coerceAtLeast(4f)
                Box(
                    Modifier.size(width = 18.dp, height = h.dp).clip(RoundedCornerShape(8.dp)).background(
                        if (minuti >= obiettivo) Brush.verticalGradient(listOf(Colori.Arancio, Color(0xFFFFC266)))
                        else if (minuti > 0) Brush.verticalGradient(listOf(Colori.Blu, Color(0xFF6FA0FF)))
                        else Brush.verticalGradient(listOf(Colori.Bordo, Colori.Bordo)),
                    ),
                )
                Spacer(Modifier.height(6.dp))
                Text(giorno, fontSize = 11.sp, color = Colori.TestoSoft, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun Copyright(modifier: Modifier = Modifier) {
    Text(
        "© Roberto Di Flumeri",
        modifier = modifier.fillMaxWidth().padding(vertical = 18.dp),
        textAlign = TextAlign.Center, fontSize = 12.sp, color = Colori.TestoSoft,
    )
}
