// © Roberto Di Flumeri
package com.opticpro.suite.ui.ophthalmology

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.opticpro.suite.ui.common.*

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Tavole pseudoisocromatiche generate dall'app (NON riproduzioni delle tavole Ishihara, protette da copyright).
 * La prima è di controllo (la vedono tutti); nelle altre numero e sfondo stanno sulla linea di confusione rosso-verde.
 * Utile come screening di massima: non sostituisce un test Ishihara/D-15 certificato.
 */
private class Plate(val numero: String, val figura: List<Color>, val sfondo: List<Color>)
private val arancio = listOf(Color(0xFFE08A5B), Color(0xFFD27C4E), Color(0xFFEB9C70))
private val oliva = listOf(Color(0xFFA0A05A), Color(0xFF90914C), Color(0xFFB0B06C))
private val plates = listOf(
    Plate("12", listOf(Color(0xFFE0793A), Color(0xFFD56B2C)), listOf(Color(0xFF7C93B8), Color(0xFF8DA3C6), Color(0xFF6C83A8))),
    Plate("8", arancio, oliva), Plate("29", arancio, oliva), Plate("5", oliva, arancio), Plate("74", arancio, oliva), Plate("6", oliva, arancio),
)
private class Punto(val x: Float, val y: Float, val r: Float, val c: Color)

/** Cerchi che non si toccano in un disco di raggio 1; dentro le cifre prendono i colori della figura. */
private fun genera(p: Plate, seme: Int): List<Punto> {
    val n = 240
    val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
    val paint = Paint().apply { isAntiAlias = false; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER; textSize = if (p.numero.length == 1) 200f else 160f }
    android.graphics.Canvas(bmp).drawText(p.numero, n / 2f, n / 2f - (paint.ascent() + paint.descent()) / 2, paint)
    val rnd = Random(seme)
    val punti = ArrayList<Punto>()
    for (raggio in listOf(.036f, .028f, .021f, .015f)) repeat(4200) {
        val x = rnd.nextFloat() * 2 - 1; val y = rnd.nextFloat() * 2 - 1
        val r = raggio * (.85f + rnd.nextFloat() * .3f)
        if (hypot(x, y) + r < 1f && punti.none { hypot(it.x - x, it.y - y) < it.r + r + .004f }) {
            val px = ((x + 1) / 2 * n).toInt().coerceIn(0, n - 1); val py = ((y + 1) / 2 * n).toInt().coerceIn(0, n - 1)
            val dentro = android.graphics.Color.alpha(bmp.getPixel(px, py)) > 0
            punti += Punto(x, y, r, (if (dentro) p.figura else p.sfondo).random(rnd))
        }
    }
    bmp.recycle()
    return punti
}

@Composable
fun ColorVisionTestScreen(onBack: () -> Unit) {
    val mostra = remember { mutableStateMapOf<Int, Boolean>() }
    ToolScaffold("Test colori (pseudoisocromatico)", onBack) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            item { Text("Luminosità dello schermo alta, filtro notturno spento, circa 70 cm di distanza, 3 secondi per tavola. Che numero vede il paziente? Tavole generate dall'app: screening di massima, non un test certificato.", style = MaterialTheme.typography.bodySmall) }
            itemsIndexed(plates) { i, plate ->
                val punti by produceState<List<Punto>?>(null) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { genera(plate, 40 + i) } }
                Text("Tavola ${i + 1}" + if (i == 0) " (controllo: la vedono tutti)" else "", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
                Canvas(Modifier.widthIn(max = 340.dp).fillMaxWidth().aspectRatio(1f)) {
                    val r = size.width / 2
                    drawCircle(Color(0xFFF3EFE6), r)
                    punti?.forEach { drawCircle(it.c, it.r * r * .97f, Offset(r + it.x * r * .97f, r + it.y * r * .97f)) }
                }
                TextButton({ mostra[i] = mostra[i] != true }) { Text(if (mostra[i] == true) "Numero: ${plate.numero}" else "Mostra il numero") }
            }
            item { Text("Se il paziente legge la tavola 1 ma non una o più delle altre, approfondisci con un test certificato.", style = MaterialTheme.typography.bodySmall) }
        }
    }
}
