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

import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.roundToInt

/** Marcatore d'asse per IOL toriche in notazione TABO: si trascina la linea rossa fino all'asse target. */
@Composable
fun AxisFinderIolScreen(onBack: () -> Unit) {
    var targetAxis by remember { mutableStateOf(90f) }
    var currentAngleDeg by remember { mutableStateOf(0f) }
    ToolScaffold("Axis Finder per IOL toriche", onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text("Asse target (da biometria): ${targetAxis.roundToInt()}°")
            Slider(value = targetAxis, onValueChange = { targetAxis = it.roundToInt().toFloat() }, valueRange = 0f..180f)
            Text("Trascina la linea rossa sull'asse marcato. Scala TABO vista dal chirurgo di fronte al paziente: 0° a destra, in senso antiorario.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Canvas(Modifier.weight(1f).fillMaxWidth().pointerInput(Unit) {
                fun c() = Offset(size.width / 2f, size.height / 2f)
                detectDragGestures(onDragStart = { currentAngleDeg = asseTabo(c(), it) }) { change, _ -> change.consume(); currentAngleDeg = asseTabo(c(), change.position) }
            }) {
                val r = minOf(size.width, size.height) / 2 * .82f
                drawCircle(Color.Gray, r, center, style = Stroke(3f))
                val paint = android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER; textSize = r * .09f; color = 0xFFB3B3B3.toInt() }
                for (g in 0 until 360 step 5) {
                    drawLine(Color.Gray, puntoAsse(center, r * if (g % 10 == 0) .93f else .965f, g.toFloat()), puntoAsse(center, r, g.toFloat()), strokeWidth = 2f)
                    if (g % 30 == 0) { val p = puntoAsse(center, r * 1.12f, g.toFloat()); drawContext.canvas.nativeCanvas.drawText("${g % 180}°", p.x, p.y + paint.textSize * .35f, paint) }
                }
                drawLine(Color(0xFF00E676), puntoAsse(center, r, targetAxis + 180), puntoAsse(center, r, targetAxis), strokeWidth = 5f)
                drawLine(Color(0xFFFF5252), puntoAsse(center, r, currentAngleDeg + 180), puntoAsse(center, r, currentAngleDeg), strokeWidth = 7f)
            }
            val diff = scartoAssi(currentAngleDeg, targetAxis)
            Text("Marcatura: ${currentAngleDeg.roundToInt()}°  |  scarto: ${diff.roundToInt()}°", style = MaterialTheme.typography.titleMedium)
            Text(if (diff.roundToInt() == 0) "Allineato all'asse target." else "Ogni grado di rotazione toglie circa il 3% della correzione cilindrica.", style = MaterialTheme.typography.bodySmall,
                color = if (diff.roundToInt() == 0) Color(0xFF81C784) else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
