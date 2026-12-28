// © Roberto Di Flumeri
package com.opticpro.suite.ui.optometry

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.opticpro.suite.ui.common.*

/** Griglia di Amsler 20×20 a quadretti regolari (5 mm se lo schermo lo permette) con punto di fissazione. */
@Composable
fun AmslerGridScreen(onBack: () -> Unit) {
    ToolScaffold("Amsler Grid", onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Copri un occhio, fissa il punto centrale a ~30cm. Segnala eventuali linee ondulate, distorte o aree mancanti.", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val lato = minOf(maxWidth, maxHeight)
                WhiteBoard(Modifier.size(lato)) {
                    val n = 20
                    val c = (size.width - 4f) / n
                    for (i in 0..n) {
                        val p = 2f + i * c
                        drawLine(Color.Black, Offset(p, 2f), Offset(p, size.height - 2f), strokeWidth = 2f)
                        drawLine(Color.Black, Offset(2f, p), Offset(size.width - 2f, p), strokeWidth = 2f)
                    }
                    drawCircle(Color.Red, radius = c * .3f, center = center)
                }
            }
        }
    }
}
