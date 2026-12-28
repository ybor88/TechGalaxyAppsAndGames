// Optools — parti comuni degli strumenti: struttura della schermata, numeri con la virgola, misure in mm reali. © Roberto Di Flumeri
package com.opticpro.suite.ui.common

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale

/** Barra con titolo e freccia indietro, uguale per tutti gli strumenti. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolScaffold(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Indietro") } },
            actions = actions,
        )
    }, content = content)
}

/** Pagina con campi e risultati: scorre e lascia spazio alla tastiera. */
@Composable
fun FormColumn(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp), content = content)

/** Numero scritto dall'utente: accetta sia la virgola italiana sia il punto. */
fun String.num(): Double? = trim().replace(',', '.').replace('−', '-').toDoubleOrNull()?.takeIf { it.isFinite() }

fun Double.it(decimali: Int): String = String.format(Locale.ITALY, "%.${decimali}f", this)

/** Campo numerico; con [segno] c'è il pulsante ± (molte tastiere numeriche non hanno il meno). */
@Composable
fun NumField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, segno: Boolean = false) {
    OutlinedTextField(
        value, { t -> if (t.length <= 8 && t.all { it.isDigit() || it in ",.-+" }) onChange(t) },
        label = { Text(label) }, singleLine = true, isError = value.isNotBlank() && value != "-" && value.num() == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        trailingIcon = if (segno) ({ TextButton({ onChange(if (value.startsWith("-")) value.drop(1) else "-" + value.removePrefix("+")) }) { Text("±", style = MaterialTheme.typography.titleLarge) } }) else null,
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
    )
}

/**
 * Millimetri reali sullo schermo: parte dalla densità dichiarata dal telefono e si può calibrare
 * appoggiando una carta di credito allo schermo (85,6 mm). La calibrazione resta salvata.
 */
object Schermo {
    const val CARTA_MM = 85.6
    const val CARTA_ALTA_MM = 53.98
    private var pxPerMm by mutableStateOf(0f)
    var calibrato by mutableStateOf(false)
        private set

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("optools", Context.MODE_PRIVATE)

    fun pxPerMm(c: Context): Float {
        if (pxPerMm <= 0f) {
            val salvato = prefs(c).getFloat("pxPerMm", 0f)
            calibrato = salvato > 0f
            val dm = c.resources.displayMetrics
            val stima = dm.xdpi / 25.4f
            pxPerMm = if (calibrato) salvato else if (stima in 2f..40f) stima else dm.densityDpi / 25.4f
        }
        return pxPerMm
    }

    fun salva(c: Context, v: Float) {
        pxPerMm = v; calibrato = true
        prefs(c).edit().putFloat("pxPerMm", v).apply()
    }
}

/** Avviso con il collegamento alla calibrazione, negli strumenti che dipendono dalle dimensioni reali. */
@Composable
fun CalibrationHint(onCalibrate: () -> Unit) {
    Schermo.pxPerMm(LocalContext.current)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(if (Schermo.calibrato) "Schermo calibrato: misure in mm reali." else "Misure stimate: calibra lo schermo con una carta di credito.",
            style = MaterialTheme.typography.bodySmall, color = if (Schermo.calibrato) Color(0xFF81C784) else Color(0xFFFFB74D), modifier = Modifier.weight(1f))
        TextButton(onClick = onCalibrate) { Text(if (Schermo.calibrato) "Ricalibra" else "Calibra") }
    }
}

@Composable
fun CalibrationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var v by remember { mutableStateOf(Schermo.pxPerMm(context)) }
    val base = remember { context.resources.displayMetrics.let { d -> (d.xdpi / 25.4f).takeIf { it in 2f..40f } ?: (d.densityDpi / 25.4f) } }
    ToolScaffold("Calibra lo schermo", onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text("Appoggia una carta di credito (o la tessera sanitaria) sullo schermo, con il lato lungo in verticale. Muovi il cursore finché i lati del rettangolo azzurro coincidono con i bordi della carta: basta la larghezza.")
            Slider(value = v, onValueChange = { v = it }, valueRange = base * .75f..base * 1.3f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ v = (v - base * .002f) }) { Text("−") }
                OutlinedButton({ v = (v + base * .002f) }) { Text("+") }
                Button({ Schermo.salva(context, v); onBack() }) { Text("Salva") }
            }
            Spacer(Modifier.height(12.dp))
            Canvas(Modifier.weight(1f).fillMaxWidth()) {
                val w = Schermo.CARTA_ALTA_MM.toFloat() * v; val h = Schermo.CARTA_MM.toFloat() * v
                drawRoundRect(Color(0xFF4FC3F7), Offset((size.width - w) / 2, 0f), Size(w, h), CornerRadius(3.2f * v))
            }
        }
    }
}

/** Ottotipo E di Snellen esatto: griglia 5×5, lato [lato] px. [verso]: 0 destra, 1 giù, 2 sinistra, 3 su. */
fun DrawScope.tumblingE(topLeft: Offset, lato: Float, verso: Int, color: Color = Color.Black) {
    val u = lato / 5
    rotate(verso * 90f, Offset(topLeft.x + lato / 2, topLeft.y + lato / 2)) {
        drawRect(color, topLeft, Size(u, lato))
        for (i in 0..2) drawRect(color, Offset(topLeft.x, topLeft.y + i * 2 * u), Size(lato, u))
    }
}

/** Foglio bianco su cui disegnare i test (tratti neri sempre leggibili). */
@Composable
fun WhiteBoard(modifier: Modifier = Modifier, onDraw: DrawScope.() -> Unit) = Canvas(modifier.background(Color.White), onDraw)
