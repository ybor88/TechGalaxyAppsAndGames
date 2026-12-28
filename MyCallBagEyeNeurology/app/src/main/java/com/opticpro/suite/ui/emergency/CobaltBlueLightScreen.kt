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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.opticpro.suite.ui.common.*

import android.app.Activity
import android.view.WindowManager

/** Porta lo schermo alla luminosità massima finché lo strumento è aperto. */
@Composable
fun MaxBrightness() {
    val activity = LocalContext.current as? Activity
    DisposableEffect(Unit) {
        fun imposta(v: Float) = activity?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = v } }
        imposta(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL)
        onDispose { imposta(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) }
    }
}

/** Illuminatore blu cobalto: lo schermo diventa la sorgente di luce blu per l'esame con fluoresceina (abrasioni corneali). */
@Composable
fun CobaltBlueLightScreen(onBack: () -> Unit) {
    var illuminatorMode by remember { mutableStateOf(true) }
    ToolScaffold("Luce blu cobalto", onBack) { padding ->
        if (illuminatorMode) {
            MaxBrightness()
            Box(Modifier.fillMaxSize().padding(padding).background(Color(0xFF0026FF)), contentAlignment = Alignment.BottomCenter) {
                Button(onClick = { illuminatorMode = false }, modifier = Modifier.padding(24.dp)) { Text("Passa a modalità osservazione (fotocamera)") }
            }
        } else Column(Modifier.fillMaxSize().padding(padding)) {
            Text("Applica fluoresceina, illumina l'occhio con una sorgente blu esterna e osserva la fluorescenza verde delle abrasioni corneali attraverso la fotocamera.",
                modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
            CameraCapturePreview(modifier = Modifier.weight(1f).fillMaxWidth())
            Button(onClick = { illuminatorMode = true }, modifier = Modifier.padding(16.dp)) { Text("Torna a modalità illuminatore") }
        }
    }
}
