// © Roberto Di Flumeri
package com.opticpro.suite.ui.optometry

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.opticpro.suite.ui.common.*
import kotlin.random.Random

// Altezza standard (mm) degli ottotipi Snellen se il test fosse eseguito a 6 metri (5' d'arco a 6/6).
internal val snellenLines = listOf(
    "6/60" to 87.3, "6/36" to 52.4, "6/24" to 34.9, "6/18" to 26.2,
    "6/12" to 17.5, "6/9" to 13.1, "6/6" to 8.7, "6/5" to 7.3, "6/4" to 5.8
)

@Composable
fun VisionChartScreen(onBack: () -> Unit, onCalibrate: () -> Unit) {
    var distanceM by remember { mutableStateOf(3f) }
    var seme by remember { mutableStateOf(1) }
    val pxMm = Schermo.pxPerMm(LocalContext.current)
    val density = LocalDensity.current
    ToolScaffold("Tabella acuità visiva", onBack, actions = { TextButton({ seme++ }) { Text("Cambia E") } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text("Distanza di test: ${distanceM.toDouble().it(1)} m")
                Slider(value = distanceM, onValueChange = { distanceM = Math.round(it * 2) / 2f }, valueRange = 1f..6f, steps = 9)
                Text("Metti il dispositivo alla distanza scelta. Il paziente indica la direzione delle gambe della E: la dimensione si adatta alla distanza.",
                    style = MaterialTheme.typography.bodySmall)
                CalibrationHint(onCalibrate)
            }
            LazyColumn(Modifier.fillMaxSize().background(Color.White), contentPadding = PaddingValues(vertical = 16.dp)) {
                items(snellenLines) { (label, baseHeightMm) ->
                    val lato = (baseHeightMm * distanceM / 6.0 * pxMm).toFloat()
                    val versi = remember(seme) { Random(seme * 100 + label.hashCode()).let { r -> List(5) { r.nextInt(4) } } }
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            val largo = constraints.maxWidth.toFloat()
                            val quante = ((largo + lato) / (2 * lato)).toInt().coerceAtMost(5)
                            if (quante < 1) Text("Troppo grande per questo schermo: riduci la distanza.", color = Color(0xFF666666), style = MaterialTheme.typography.bodySmall)
                            else Canvas(Modifier.fillMaxWidth().height(with(density) { lato.toDp() })) {
                                val x0 = (size.width - (2 * quante - 1) * lato) / 2
                                for (i in 0 until quante) tumblingE(Offset(x0 + i * 2 * lato, 0f), lato, versi[i])
                            }
                        }
                        Text(label, color = Color(0xFF444444), modifier = Modifier.padding(start = 12.dp).width(40.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
