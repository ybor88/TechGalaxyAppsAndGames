// © Roberto Di Flumeri
package com.opticpro.suite.ui.ophthalmology

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.opticpro.suite.ui.common.*
import androidx.compose.ui.unit.dp

/** Retinoscopia al comodino: neutralizza il riflesso e sottrae la correzione per la distanza di lavoro per ottenere il potere netto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefractionBedsideScreen(onBack: () -> Unit) {
    var grossPower by remember { mutableStateOf("") }
    var workingDistanceCm by remember { mutableStateOf("67") }

    val gross = grossPower.num()
    val wd = workingDistanceCm.num()
    val workingDistanceCorrection = if (wd != null && wd > 0) 100.0 / wd else null
    val netPower = if (gross != null && workingDistanceCorrection != null) gross - workingDistanceCorrection else null

    ToolScaffold("Refrazione approssimata al comodino", onBack) { padding ->
        FormColumn(padding) {
            Text(
                "Esegui la retinoscopia con lenti di neutralizzazione al letto del paziente. Inserisci il potere " +
                    "lordo di neutralizzazione e la distanza di lavoro per ottenere il potere netto (retinoscopia)."
            )
            Spacer(Modifier.height(16.dp))
            NumField(grossPower, { grossPower = it }, "Potere lordo di neutralizzazione (D)", segno = true)
            Spacer(Modifier.height(8.dp))
            NumField(workingDistanceCm, { workingDistanceCm = it }, "Distanza di lavoro (cm)")
            Spacer(Modifier.height(24.dp))
            workingDistanceCorrection?.let {
                Text("Correzione distanza di lavoro: -${it.toDouble().it(2)} D", style = MaterialTheme.typography.bodyMedium)
            }
            netPower?.let {
                Text("Potere netto stimato: ${it.toDouble().it(2)} D", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}
