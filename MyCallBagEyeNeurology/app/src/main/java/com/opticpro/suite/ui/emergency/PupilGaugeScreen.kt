// © Roberto Di Flumeri
package com.opticpro.suite.ui.emergency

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

/** Pupillometro a cerchi pieni da 1 a 9 mm in dimensione reale (schermo calibrabile con una carta di credito). */
@Composable
fun PupilGaugeScreen(onBack: () -> Unit, onCalibrate: () -> Unit) {
    val pxMm = Schermo.pxPerMm(LocalContext.current)
    ToolScaffold("Calibro pupillare", onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text("Accosta lo schermo alla guancia del paziente e confronta il diametro della pupilla con i cerchi (mm). Annota anche la reazione alla luce e l'anisocoria (differenza ≥1 mm).")
            CalibrationHint(onCalibrate)
            WhiteBoard(Modifier.weight(1f).fillMaxWidth()) {
                val paint = android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER; textSize = 14.dp.toPx(); color = 0xFF333333.toInt() }
                for (mm in 1..9) {
                    val col = (mm - 1) % 3; val riga = (mm - 1) / 3
                    val c = Offset(size.width * (col + .5f) / 3, size.height * (riga + .42f) / 3)
                    drawCircle(Color.Black, mm * pxMm / 2, c)
                    drawContext.canvas.nativeCanvas.drawText("$mm mm", c.x, c.y + 4.5f * pxMm + paint.textSize * 1.4f, paint)
                }
            }
        }
    }
}
