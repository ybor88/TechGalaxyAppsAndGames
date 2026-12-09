// LifeHub AI — grafici disegnati con Canvas: barre, entrate/uscite, ciambella. © Roberto Di Flumeri
package com.lifehub.ai.ui.componenti

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifehub.ai.ui.C

/** Barre verticali con etichetta sotto e valore sopra. */
@Composable
fun GraficoBarre(valori: List<Float>, etichette: List<String>, colore: Color, modifier: Modifier = Modifier, testoValore: (Float) -> String = { if (it == 0f) "" else it.toInt().toString() }, evidenzia: Int = -1) {
    val max = (valori.maxOrNull() ?: 0f).coerceAtLeast(1f)
    Column(modifier) {
        Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
            valori.forEachIndexed { i, v ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Text(testoValore(v), fontSize = 10.sp, color = C.Tenue, maxLines = 1)
                    val c = if (evidenzia == -1 || evidenzia == i) colore else colore.copy(alpha = .45f)
                    Canvas(Modifier.width(18.dp).height((96 * (v / max)).coerceAtLeast(3f).dp)) {
                        drawRoundRect(c, cornerRadius = CornerRadius(6.dp.toPx()))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            etichette.forEach { Text(it, fontSize = 11.sp, color = C.Tenue, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        }
    }
}

/** Entrate (verde) e uscite (rosa) affiancate per ogni mese. */
@Composable
fun GraficoEntrateUscite(entrate: List<Float>, uscite: List<Float>, etichette: List<String>, modifier: Modifier = Modifier) {
    val max = ((entrate + uscite).maxOrNull() ?: 0f).coerceAtLeast(1f)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(130.dp)) {
            val n = etichette.size
            val slot = size.width / n
            val barra = slot * .26f
            for (i in 0 until n) {
                val x = slot * i + slot / 2
                val he = size.height * (entrate[i] / max)
                val hu = size.height * (uscite[i] / max)
                drawRoundRect(C.Verde, Offset(x - barra - 2f, size.height - he), Size(barra, he.coerceAtLeast(2f)), CornerRadius(5.dp.toPx()))
                drawRoundRect(C.Rosa, Offset(x + 2f, size.height - hu), Size(barra, hu.coerceAtLeast(2f)), CornerRadius(5.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            etichette.forEach { Text(it, fontSize = 11.sp, color = C.Tenue, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        }
    }
}

/** Ciambella delle quote (es. spese per categoria). */
@Composable
fun Ciambella(valori: List<Float>, colori: List<Color>, modifier: Modifier = Modifier, spessore: Float = 22f) {
    val tot = valori.sum().coerceAtLeast(0.0001f)
    Canvas(modifier) {
        val s = spessore.dp.toPx()
        val lato = size.minDimension - s
        val tl = Offset((size.width - lato) / 2, (size.height - lato) / 2)
        if (valori.all { it == 0f }) {
            drawArc(Color(0x22FFFFFF), 0f, 360f, false, tl, Size(lato, lato), style = Stroke(s))
            return@Canvas
        }
        var inizio = -90f
        valori.forEachIndexed { i, v ->
            val ang = 360f * v / tot
            drawArc(colori[i % colori.size], inizio, (ang - 1.5f).coerceAtLeast(0.5f), false, tl, Size(lato, lato), style = Stroke(s, cap = StrokeCap.Butt))
            inizio += ang
        }
    }
}

/** Anello di avanzamento (abitudini, obiettivi). */
@Composable
fun Anello(percentuale: Float, colore: Color, modifier: Modifier = Modifier, spessore: Float = 7f) {
    Canvas(modifier) {
        val s = spessore.dp.toPx()
        val lato = size.minDimension - s
        val tl = Offset((size.width - lato) / 2, (size.height - lato) / 2)
        drawArc(Color(0x22FFFFFF), 0f, 360f, false, tl, Size(lato, lato), style = Stroke(s))
        drawArc(colore, -90f, 360f * percentuale.coerceIn(0f, 1f), false, tl, Size(lato, lato), style = Stroke(s, cap = StrokeCap.Round))
    }
}
