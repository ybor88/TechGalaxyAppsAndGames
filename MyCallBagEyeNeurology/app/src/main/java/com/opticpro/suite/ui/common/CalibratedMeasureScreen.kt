// © Roberto Di Flumeri
package com.opticpro.suite.ui.common

import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

/**
 * Misura calibrata a 2 punti: si blocca l'immagine, si allineano 2 marker blu su un oggetto di larghezza nota e
 * 2 marker verdi sulla grandezza da misurare (PD, esoftalmometria, riflesso corneale).
 */
@Composable
fun CalibratedMeasureScreen(
    title: String,
    instructions: String,
    onBack: () -> Unit,
    defaultRefWidthMm: String = "85,6",
    resultLabel: String,
    facing: Int = CameraSelector.LENS_FACING_FRONT,
    computeResult: (measuredMm: Double) -> String
) {
    var refWidthMm by remember { mutableStateOf(defaultRefWidthMm) }
    var lato by remember { mutableStateOf(facing) }
    var mosso by remember { mutableStateOf(false) } // finché i marker non si spostano il numero non ha significato
    var fermo by remember { mutableStateOf<Bitmap?>(null) }
    var preview by remember { mutableStateOf<PreviewView?>(null) }
    // posizioni in frazione del riquadro (blu, blu, verde, verde), così valgono su ogni schermo
    val punti = remember { mutableStateListOf(Offset(.2f, .3f), Offset(.8f, .3f), Offset(.35f, .6f), Offset(.65f, .6f)) }
    var box by remember { mutableStateOf(androidx.compose.ui.geometry.Size(1f, 1f)) }
    fun px(i: Int) = Offset(punti[i].x * box.width, punti[i].y * box.height)
    fun dist(a: Int, b: Int) = (px(b) - px(a)).let { hypot(it.x.toDouble(), it.y.toDouble()) }
    val calPx = dist(0, 1)
    val widthMm = refWidthMm.num() ?: 0.0
    val measuredMm = if (calPx > 1) dist(2, 3) / calPx * widthMm else 0.0

    ToolScaffold(title, onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.padding(horizontal = 12.dp)) {
                Text(instructions, style = MaterialTheme.typography.bodySmall)
                NumField(refWidthMm, { refWidthMm = it }, "Larghezza oggetto di riferimento (mm)")
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                key(lato) { CameraCapturePreview(modifier = Modifier.fillMaxSize(), facing = lato, onView = { preview = it }) }
                fermo?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
                Canvas(Modifier.fillMaxSize().onSizeChanged { box = androidx.compose.ui.geometry.Size(it.width.toFloat(), it.height.toFloat()) }.pointerInput(Unit) {
                    var quale = 0
                    detectDragGestures(onDragStart = { p ->
                        quale = (0..3).minByOrNull { i -> hypot(punti[i].x * size.width - p.x, punti[i].y * size.height - p.y) } ?: 0
                    }) { change, drag ->
                        change.consume(); mosso = true
                        punti[quale] = Offset((punti[quale].x + drag.x / size.width).coerceIn(0f, 1f), (punti[quale].y + drag.y / size.height).coerceIn(0f, 1f))
                    }
                }) {
                    val r = 14.dp.toPx()
                    for ((a, b, c) in listOf(Triple(0, 1, Color(0xFF2979FF)), Triple(2, 3, Color(0xFF00E676)))) {
                        drawLine(c, px(a), px(b), strokeWidth = 2.dp.toPx())
                        for (i in listOf(a, b)) { // mirino vuoto: si vede il punto sotto
                            drawCircle(Color.Black.copy(alpha = .5f), r, px(i), style = Stroke(5.dp.toPx()))
                            drawCircle(c, r, px(i), style = Stroke(3.dp.toPx()))
                            drawCircle(c, 2.dp.toPx(), px(i))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ fermo = if (fermo == null) preview?.bitmap else null }, Modifier.weight(1f)) { Text(if (fermo == null) "Blocca immagine" else "Riprendi") }
                OutlinedButton({ fermo = null; lato = if (lato == CameraSelector.LENS_FACING_FRONT) CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_FRONT }) { Text("Gira camera") }
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 16.dp, end = 16.dp, bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(resultLabel, style = MaterialTheme.typography.titleMedium)
                Text(if (mosso) computeResult(measuredMm) else "sposta i marker", style = if (mosso) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
