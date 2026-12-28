// © Roberto Di Flumeri
package com.opticpro.suite.ui.optometry

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.opticpro.suite.ui.common.*
import kotlin.math.roundToInt
import kotlin.random.Random

/** Ottotipo E singolo circondato da quattro barre a mezza altezza di distanza (crowding). */
@Composable
fun CrowdingBarsScreen(onBack: () -> Unit, onCalibrate: () -> Unit) {
    var distanceM by remember { mutableStateOf(3f) }
    var lineIndex by remember { mutableStateOf(4) } // 6/12 di default
    var verso by remember { mutableStateOf(0) }
    val righe = snellenLines.take(7)
    val (label, baseHeightMm) = righe[lineIndex]
    val lato = (baseHeightMm * distanceM / 6.0 * Schermo.pxPerMm(LocalContext.current)).toFloat()
    ToolScaffold("Crowding bars", onBack, actions = { TextButton({ verso = (verso + 1 + Random.nextInt(3)) % 4 }) { Text("Cambia E") } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text("Ottotipo singolo affiancato da barre di affollamento, utile per screening pediatrico (ambliopia).")
            Spacer(Modifier.height(8.dp))
            Text("Distanza di test: ${distanceM.toDouble().it(1)} m")
            Slider(value = distanceM, onValueChange = { distanceM = Math.round(it * 2) / 2f }, valueRange = 1f..6f, steps = 9)
            Text("Riga: $label")
            Slider(value = lineIndex.toFloat(), onValueChange = { lineIndex = it.roundToInt() }, valueRange = 0f..(righe.size - 1).toFloat(), steps = righe.size - 2)
            CalibrationHint(onCalibrate)
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val entra = lato * 2.4f <= minOf(constraints.maxWidth, constraints.maxHeight)
                WhiteBoard(Modifier.fillMaxSize()) {
                    if (!entra) return@WhiteBoard
                    val u = lato / 5; val g = lato / 2
                    val o = Offset(center.x - lato / 2, center.y - lato / 2)
                    tumblingE(o, lato, verso)
                    drawRect(Color.Black, Offset(o.x - g - u, o.y), Size(u, lato))
                    drawRect(Color.Black, Offset(o.x + lato + g, o.y), Size(u, lato))
                    drawRect(Color.Black, Offset(o.x, o.y - g - u), Size(lato, u))
                    drawRect(Color.Black, Offset(o.x, o.y + lato + g), Size(lato, u))
                }
                if (!entra) Text("Troppo grande per questo schermo: riduci la distanza o scegli una riga più piccola.", color = Color(0xFF666666), modifier = Modifier.padding(24.dp))
            }
        }
    }
}
