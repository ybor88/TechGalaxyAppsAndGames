// © Roberto Di Flumeri
package com.opticpro.suite.ui.calculators

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.opticpro.suite.ui.common.*
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QtcCalculatorScreen(onBack: () -> Unit) {
    var qtMs by remember { mutableStateOf("") }
    var rrSec by remember { mutableStateOf("") } // intervallo RR in secondi (60/FC)

    val qt = qtMs.num()
    var fc by remember { mutableStateOf(true) } // true: si inserisce la frequenza cardiaca, false: l'intervallo RR
    val rr = rrSec.num()?.let { v -> if (fc) (if (v > 0) 60 / v else null) else v }
    val qtc = if (qt != null && rr != null && rr > 0) qt / sqrt(rr) else null

    ToolScaffold("QTc (Bazett)", onBack) { padding ->
        FormColumn(padding) {
            NumField(qtMs, { qtMs = it }, "QT misurato (ms)")
            Spacer(Modifier.height(8.dp))
            Row {
                FilterChip(fc, { if (!fc) { fc = true; rrSec = "" } }, label = { Text("Frequenza (bpm)") })
                Spacer(Modifier.width(8.dp))
                FilterChip(!fc, { if (fc) { fc = false; rrSec = "" } }, label = { Text("Intervallo RR (s)") })
            }
            NumField(rrSec, { rrSec = it }, if (fc) "Frequenza cardiaca (bpm)" else "Intervallo RR (secondi, 60/FC)")
            Spacer(Modifier.height(24.dp))
            if (qtc != null) {
                Text("QTc: ${qtc.toDouble().it(0)} ms", style = MaterialTheme.typography.headlineSmall)
                Text(when { qtc >= 500 -> "Molto prolungato (≥500 ms): rischio aritmico elevato."; qtc > 460 -> "Prolungato (uomo >450, donna >460 ms): valutare rischio aritmico."; qtc > 450 -> "Prolungato nell'uomo (>450 ms); al limite nella donna (>460 ms)."; else -> "Nei limiti (uomo ≤450, donna ≤460 ms)." },
                    color = if (qtc > 450) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
