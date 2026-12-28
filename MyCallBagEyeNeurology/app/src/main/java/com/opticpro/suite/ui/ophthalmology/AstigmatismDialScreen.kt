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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.opticpro.suite.ui.common.*

import kotlin.math.roundToInt

/** Quadrante per astigmatismo: si tocca la linea che il paziente vede più nitida e si legge l'asse del cilindro negativo. */
@Composable
fun AstigmatismDialScreen(onBack: () -> Unit) {
    var scelta by remember { mutableStateOf<Int?>(null) }
    ToolScaffold("Astigmatism Dial", onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text("Con l'occhio annebbiato, chiedi al paziente quale linea appare più nera e nitida, poi toccala. L'asse del cilindro negativo è perpendicolare a quella linea.")
            Spacer(Modifier.height(12.dp))
            WhiteBoard(Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) {
                detectTapGestures { p -> scelta = ((asseTabo(Offset(size.width / 2f, size.height / 2f), p) / 10).roundToInt() * 10) % 180 }
            }) {
                val r = minOf(size.width, size.height) / 2 * .85f
                val paint = android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER; textSize = r * .075f; color = 0xFF555555.toInt() }
                for (g in 0 until 180 step 10) {
                    val sel = scelta == g
                    drawLine(if (sel) Color(0xFFD32F2F) else Color.Black, puntoAsse(center, r * .12f, g.toFloat()), puntoAsse(center, r, g.toFloat()), strokeWidth = if (sel) 9f else 5f)
                    drawLine(if (sel) Color(0xFFD32F2F) else Color.Black, puntoAsse(center, r * .12f, g + 180f), puntoAsse(center, r, g + 180f), strokeWidth = if (sel) 9f else 5f)
                    if (g % 30 == 0) for (k in listOf(g, g + 180)) {
                        val p = puntoAsse(center, r * 1.09f, k.toFloat())
                        drawContext.canvas.nativeCanvas.drawText("${if (g == 0) 180 else g}°", p.x, p.y + paint.textSize * .35f, paint)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val s = scelta
            Text(if (s == null) "Tocca la linea più nitida." else "Linea ${if (s == 0) 180 else s}° → asse del cilindro negativo: ${((s + 90) % 180).let { if (it == 0) 180 else it }}°",
                style = MaterialTheme.typography.titleMedium)
        }
    }
}
