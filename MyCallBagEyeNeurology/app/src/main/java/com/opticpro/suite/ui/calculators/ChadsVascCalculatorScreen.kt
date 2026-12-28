// © Roberto Di Flumeri
package com.opticpro.suite.ui.calculators

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.opticpro.suite.ui.common.*
import androidx.compose.ui.unit.dp

private data class Criterion(val label: String, val points: Int)

private val criteria = listOf(
    Criterion("Scompenso cardiaco/disfunzione VS", 1),
    Criterion("Ipertensione", 1),
    Criterion("Età ≥75 anni", 2),
    Criterion("Diabete mellito", 1),
    Criterion("Ictus/TIA/tromboembolismo pregresso", 2),
    Criterion("Patologia vascolare (IMA, PAD, placca aortica)", 1),
    Criterion("Età 65-74 anni", 1),
    Criterion("Sesso femminile", 1),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChadsVascCalculatorScreen(onBack: () -> Unit) {
    val checked = remember { mutableStateListOf(*BooleanArray(criteria.size).toTypedArray()) }
    // le due fasce d'età si escludono a vicenda (massimo 9 punti)
    fun tocca(i: Int, on: Boolean) { checked[i] = on; if (on && i == 2) checked[6] = false; if (on && i == 6) checked[2] = false }
    val score = criteria.indices.sumOf { if (checked[it]) criteria[it].points else 0 }

    ToolScaffold("CHA₂DS₂-VASc", onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            criteria.forEachIndexed { i, c ->
                Row(Modifier.fillMaxWidth().toggleable(checked[i], role = Role.Checkbox) { on -> tocca(i, on) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = checked[i], onCheckedChange = null)
                    Spacer(Modifier.width(12.dp))
                    Text("${c.label} (+${c.points})")
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Punteggio: $score/9", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(16.dp))
        }
    }
}
