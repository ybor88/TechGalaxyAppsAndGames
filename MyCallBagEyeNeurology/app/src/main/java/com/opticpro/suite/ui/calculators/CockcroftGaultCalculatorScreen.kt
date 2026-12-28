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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CockcroftGaultCalculatorScreen(onBack: () -> Unit) {
    var ageStr by remember { mutableStateOf("") }
    var weightStr by remember { mutableStateOf("") }
    var creatinineStr by remember { mutableStateOf("") } // mg/dL
    var isFemale by remember { mutableStateOf(false) }

    val age = ageStr.num()
    val weight = weightStr.num()
    val creatinine = creatinineStr.num()

    val clearance = if (age != null && weight != null && creatinine != null && creatinine > 0) {
        val base = (140 - age) * weight / (72 * creatinine)
        if (isFemale) base * 0.85 else base
    } else null

    ToolScaffold("Cockcroft-Gault", onBack) { padding ->
        FormColumn(padding) {
            NumField(ageStr, { ageStr = it }, "Età (anni)")
            Spacer(Modifier.height(8.dp))
            NumField(weightStr, { weightStr = it }, "Peso (kg)")
            Spacer(Modifier.height(8.dp))
            NumField(creatinineStr, { creatinineStr = it }, "Creatinina sierica (mg/dL)")
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(checked = isFemale, onCheckedChange = { isFemale = it })
                Text("Sesso femminile")
            }
            Spacer(Modifier.height(24.dp))
            if (clearance != null) {
                Text("Clearance creatinina: ${clearance.toDouble().it(1)} mL/min", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}
