// © Roberto Di Flumeri
package com.opticpro.suite.ui.optometry

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.opticpro.suite.ui.common.*
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnisometropiaScreen(onBack: () -> Unit) {
    var odSphere by remember { mutableStateOf("") }
    var osSphere by remember { mutableStateOf("") }
    var odCylinder by remember { mutableStateOf("") }
    var osCylinder by remember { mutableStateOf("") }

    val odSe = (odSphere.num() ?: 0.0) + (odCylinder.num() ?: 0.0) / 2
    val osSe = (osSphere.num() ?: 0.0) + (osCylinder.num() ?: 0.0) / 2
    val diff = kotlin.math.abs(odSe - osSe)

    ToolScaffold("Anisometropia", onBack) { padding ->
        FormColumn(padding) {
            Text("Inserisci sfera e cilindro per calcolare l'equivalente sferico e la differenza tra i due occhi.")
            Spacer(Modifier.height(16.dp))
            NumField(odSphere, { odSphere = it }, "OD Sfera (D)", segno = true)
            NumField(odCylinder, { odCylinder = it }, "OD Cilindro (D)", segno = true)
            Spacer(Modifier.height(8.dp))
            NumField(osSphere, { osSphere = it }, "OS Sfera (D)", segno = true)
            NumField(osCylinder, { osCylinder = it }, "OS Cilindro (D)", segno = true)
            Spacer(Modifier.height(24.dp))
            Text("Equivalente sferico OD: ${odSe.toDouble().it(2)} D", style = MaterialTheme.typography.titleMedium)
            Text("Equivalente sferico OS: ${osSe.toDouble().it(2)} D", style = MaterialTheme.typography.titleMedium)
            Text("Anisometropia: ${diff.toDouble().it(2)} D", style = MaterialTheme.typography.titleLarge)
            if (diff >= 2.0) {
                Text("Clinicamente significativa (≥2D): valutare rischio aniseiconia.", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
