// © Roberto Di Flumeri
package com.opticpro.suite.ui.neurology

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

import kotlin.math.floor

/** Tamburo optocinetico: strisce verticali in movimento continuo per indurre ed osservare il nistagmo optocinetico (OKN). */
@Composable
fun OknDrumScreen(onBack: () -> Unit) {
    var speed by remember { mutableStateOf(150f) } // dp/s
    var reversed by remember { mutableStateOf(false) }
    var stripe by remember { mutableStateOf(30f) } // larghezza di una striscia, dp
    var pos by remember { mutableStateOf(0f) } // spostamento accumulato, dp: cambiando velocità non salta
    val v by rememberUpdatedState(if (reversed) -speed else speed)
    LaunchedEffect(Unit) {
        var prima = 0L
        while (true) withFrameNanos { t -> if (prima != 0L) pos += v * ((t - prima) / 1e9f).coerceAtMost(.1f); prima = t }
    }
    ToolScaffold("OKN Drum", onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text("Tieni lo schermo a 30-40 cm: il paziente guarda le strisce e tu osservi il nistagmo.", style = MaterialTheme.typography.bodySmall)
                Text("Velocità: ${speed.toInt()}")
                Slider(value = speed, onValueChange = { speed = it }, valueRange = 40f..400f)
                Text("Larghezza strisce: ${stripe.toInt()}")
                Slider(value = stripe, onValueChange = { stripe = it }, valueRange = 12f..80f)
                Row {
                    FilterChip(selected = reversed, onClick = { reversed = true }, label = { Text("← Sinistra") })
                    Spacer(Modifier.width(8.dp))
                    FilterChip(selected = !reversed, onClick = { reversed = false }, label = { Text("Destra →") })
                }
            }
            Canvas(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
                drawRect(Color.White)
                val w = stripe.dp.toPx(); val periodo = 2 * w
                val p = pos.dp.toPx() / periodo
                var x = (p - floor(p)) * periodo - periodo
                while (x < size.width) {
                    val da = x.coerceAtLeast(0f); val a = (x + w).coerceAtMost(size.width)
                    if (a > da) drawRect(Color.Black, Offset(da, 0f), Size(a - da, size.height))
                    x += periodo
                }
            }
        }
    }
}
