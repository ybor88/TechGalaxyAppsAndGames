// © Roberto Di Flumeri
package com.opticpro.suite.ui.optometry

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import com.opticpro.suite.ui.common.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Worth4DotScreen(onBack: () -> Unit) {
    ToolScaffold("Worth 4 Dot Test", onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text(
                "Occhiali rosso/verde con il ROSSO sull'occhio destro. Quanti punti vede il paziente? 4 = fusione, 2 rossi = soppressione OS, 3 verdi = soppressione OD, 5 = diplopia.",
                style = MaterialTheme.typography.bodyMedium
            )
            Canvas(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
                val w = size.width
                val h = size.height
                val r = minOf(w, h) * 0.07f
                drawCircle(Color.Red, r, Offset(w / 2, h * 0.25f))
                drawCircle(Color(0xFF00A651), r, Offset(w * 0.3f, h * 0.55f))
                drawCircle(Color(0xFF00A651), r, Offset(w * 0.7f, h * 0.55f))
                drawCircle(Color.White, r, Offset(w / 2, h * 0.8f))
            }
        }
    }
}
