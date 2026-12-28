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
fun BmiCalculatorScreen(onBack: () -> Unit) {
    var weightKg by remember { mutableStateOf("") }
    var heightCm by remember { mutableStateOf("") }
    val w = weightKg.num()
    val h = heightCm.num()?.div(100)
    val bmi = if (w != null && h != null && h > 0) w / (h * h) else null

    ToolScaffold("BMI Calculator", onBack) { padding ->
        FormColumn(padding) {
            NumField(weightKg, { weightKg = it }, "Peso (kg)")
            Spacer(Modifier.height(8.dp))
            NumField(heightCm, { heightCm = it }, "Altezza (cm)")
            Spacer(Modifier.height(24.dp))
            if (bmi != null) {
                Text("BMI: ${bmi.toDouble().it(1)}", style = MaterialTheme.typography.headlineSmall)
                val category = when {
                    bmi < 18.5 -> "Sottopeso"
                    bmi < 25.0 -> "Normopeso"
                    bmi < 30.0 -> "Sovrappeso"
                    else -> "Obesità"
                }
                Text(category, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
