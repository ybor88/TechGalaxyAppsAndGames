// LifeHub AI — componenti grafici comuni: schede, intestazioni, barre, campi, selettori di data e ora. © Roberto Di Flumeri
package com.lifehub.ai.ui.componenti

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifehub.ai.dominio.Formati
import com.lifehub.ai.ui.C
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import com.lifehub.ai.i18n.tr

@Composable
fun Scheda(modifier: Modifier = Modifier, brush: Brush? = null, bordo: Color = C.Bordo, onClick: (() -> Unit)? = null, padding: Int = 16, content: @Composable ColumnScope.() -> Unit) {
    val forma = RoundedCornerShape(18.dp)
    Column(
        modifier.fillMaxWidth().clip(forma)
            .then(if (brush != null) Modifier.background(brush) else Modifier.background(C.Card))
            .border(1.dp, bordo, forma)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding.dp),
        content = content,
    )
}

/** Barra in alto delle schermate secondarie, con freccia indietro e azioni. */
@Composable
fun BarraTitolo(titolo: String, sottotitolo: String? = null, indietro: (() -> Unit)? = null, azioni: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (indietro != null) IconButton(indietro) { Icon(Icons.Default.ArrowBack, tr("Back", "Indietro"), tint = C.Testo) } else Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(titolo, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sottotitolo != null) Text(sottotitolo, style = MaterialTheme.typography.bodySmall)
        }
        azioni()
    }
}

@Composable
fun Sezione(titolo: String, icona: ImageVector? = null, azione: String? = null, onAzione: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icona != null) { Icon(icona, null, tint = C.Ciano, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(titolo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (azione != null && onAzione != null) Text(azione, color = C.Ciano, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAzione).padding(6.dp))
    }
}

@Composable
fun IconaTonda(icona: ImageVector, colore: Color, dimensione: Int = 40, sfondo: Float = .18f) {
    Box(Modifier.size(dimensione.dp).clip(RoundedCornerShape((dimensione / 3.2).dp)).background(colore.copy(alpha = sfondo)), contentAlignment = Alignment.Center) {
        Icon(icona, null, tint = colore, modifier = Modifier.size((dimensione * .55).dp))
    }
}

@Composable
fun BarraProgresso(percentuale: Float, colore: Color, modifier: Modifier = Modifier, altezza: Int = 8) {
    Box(modifier.fillMaxWidth().height(altezza.dp).clip(CircleShape).background(Color(0x22FFFFFF))) {
        Box(Modifier.fillMaxWidth(percentuale.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(colore))
    }
}

@Composable
fun Etichetta(testo: String, colore: Color) {
    Text(testo, color = colore, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(colore.copy(alpha = .16f)).padding(horizontal = 7.dp, vertical = 3.dp))
}

@Composable
fun BottoneGradiente(testo: String, icona: ImageVector? = null, modifier: Modifier = Modifier, abilitato: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).background(if (abilitato) C.GradienteOrizz else Brush.horizontalGradient(listOf(C.Card2, C.Card2)))
            .clickable(enabled = abilitato, onClick = onClick).padding(horizontal = 18.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icona != null) { Icon(icona, null, tint = Color.White, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
            Text(testo, color = if (abilitato) Color.White else C.Tenue, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun Vuoto(icona: ImageVector, testo: String) {
    Column(Modifier.fillMaxWidth().border(1.dp, C.Bordo, RoundedCornerShape(16.dp)).padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icona, null, tint = C.Tenue, modifier = Modifier.size(34.dp))
        Spacer(Modifier.height(8.dp))
        Text(testo, color = C.Tenue, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun Chips(opzioni: List<Pair<String, String>>, selezionata: String, onSeleziona: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opzioni.forEach { (k, l) ->
            val on = k == selezionata
            Text(l, color = if (on) Color.White else C.Tenue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(CircleShape).then(if (on) Modifier.background(C.GradienteOrizz) else Modifier.border(1.dp, C.Bordo2, CircleShape))
                    .clickable { onSeleziona(k) }.padding(horizontal = 14.dp, vertical = 8.dp))
        }
    }
}

// ---------- Campi dei moduli ----------

@Composable
fun Campo(valore: String, onCambia: (String) -> Unit, etichetta: String, modifier: Modifier = Modifier, numerico: Boolean = false, righe: Int = 1, segnaposto: String? = null) {
    OutlinedTextField(
        value = valore, onValueChange = onCambia, label = { Text(etichetta) }, modifier = modifier.fillMaxWidth().padding(bottom = 8.dp),
        singleLine = righe == 1, minLines = righe, placeholder = segnaposto?.let { { Text(it, color = C.Tenue) } },
        keyboardOptions = KeyboardOptions(keyboardType = if (numerico) KeyboardType.Decimal else KeyboardType.Text),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.Ciano, unfocusedBorderColor = C.Bordo2, focusedLabelColor = C.Ciano, cursorColor = C.Ciano),
    )
}

/** "12,50" o "12.50" → 1250 centesimi; null se non è un importo. */
fun centesimiDa(testo: String): Long? {
    val t = testo.trim().replace("€", "").replace(" ", "")
    if (t.isEmpty()) return null
    val norm = if (t.contains(',')) t.replace(".", "").replace(',', '.') else t
    return norm.toBigDecimalOrNull()?.movePointRight(2)?.toLong()?.takeIf { it >= 0 }
}

fun testoImporto(cent: Long?): String = cent?.let { if (it % 100 == 0L) (it / 100).toString() else "%d,%02d".format(it / 100, it % 100) } ?: ""

@Composable
fun <T> Selettore(etichetta: String, opzioni: List<T>, selezionata: T, nome: (T) -> String, onSeleziona: (T) -> Unit) {
    var aperto by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        OutlinedTextField(
            value = nome(selezionata), onValueChange = {}, readOnly = true, label = { Text(etichetta) },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = C.Bordo2),
        )
        Box(Modifier.matchParentSize().clickable { aperto = true })
        DropdownMenu(aperto, { aperto = false }, modifier = Modifier.background(C.Card2)) {
            opzioni.forEach { o -> DropdownMenuItem(text = { Text(nome(o)) }, onClick = { onSeleziona(o); aperto = false }) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoData(etichetta: String, data: LocalDate?, onCambia: (LocalDate?) -> Unit, facoltativa: Boolean = false) {
    var aperto by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            OutlinedTextField(
                value = data?.let { Formati.dataLunga(it) } ?: tr("None", "Nessuna"), onValueChange = {}, readOnly = true, label = { Text(etichetta) },
                leadingIcon = { Icon(Icons.Default.Event, null) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = C.Bordo2),
            )
            Box(Modifier.matchParentSize().clickable { aperto = true })
        }
        if (facoltativa && data != null) IconButton({ onCambia(null) }) { Icon(Icons.Default.Close, tr("Remove date", "Togli data"), tint = C.Tenue) }
    }
    if (aperto) {
        val stato = rememberDatePickerState(initialSelectedDateMillis = (data ?: LocalDate.now()).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { aperto = false },
            confirmButton = { TextButton({ stato.selectedDateMillis?.let { onCambia(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }; aperto = false }) { Text("OK") } },
            dismissButton = { TextButton({ aperto = false }) { Text(tr("Cancel", "Annulla")) } },
        ) { DatePicker(stato) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoOra(minuti: Int?, onCambia: (Int?) -> Unit) {
    var aperto by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            OutlinedTextField(
                value = Formati.ora(minuti), onValueChange = {}, readOnly = true, label = { Text(tr("Time", "Ora")) },
                leadingIcon = { Icon(Icons.Default.Schedule, null) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = C.Bordo2),
            )
            Box(Modifier.matchParentSize().clickable { aperto = true })
        }
        if (minuti != null) IconButton({ onCambia(null) }) { Icon(Icons.Default.Close, tr("All day", "Tutto il giorno"), tint = C.Tenue) }
    }
    if (aperto) {
        val stato = rememberTimePickerState(initialHour = (minuti ?: 9 * 60) / 60, initialMinute = (minuti ?: 0) % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { aperto = false },
            confirmButton = { TextButton({ onCambia(stato.hour * 60 + stato.minute); aperto = false }) { Text("OK") } },
            dismissButton = { TextButton({ aperto = false }) { Text(tr("Cancel", "Annulla")) } },
            text = { TimePicker(stato) },
            containerColor = C.Card,
        )
    }
}

/** Finestra di inserimento/modifica con pulsanti Salva, Annulla ed eventualmente Elimina. */
@Composable
fun Modulo(titolo: String, onSalva: () -> Unit, onChiudi: () -> Unit, onElimina: (() -> Unit)? = null, salvabile: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    AlertDialog(
        onDismissRequest = onChiudi,
        title = { Text(titolo, style = MaterialTheme.typography.titleLarge) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), content = content) },
        confirmButton = { TextButton(onSalva, enabled = salvabile) { Text(tr("Save", "Salva"), fontWeight = FontWeight.Bold, color = if (salvabile) C.Ciano else C.Tenue) } },
        dismissButton = {
            Row {
                if (onElimina != null) TextButton(onElimina) { Text(tr("Delete", "Elimina"), color = C.Rosso) }
                TextButton(onChiudi) { Text(tr("Cancel", "Annulla"), color = C.Tenue) }
            }
        },
        containerColor = C.Card,
        shape = RoundedCornerShape(22.dp),
    )
}

@Composable
fun Interruttore(testo: String, sotto: String? = null, valore: Boolean, onCambia: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onCambia(!valore) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(testo, fontSize = 15.sp)
            if (sotto != null) Text(sotto, style = MaterialTheme.typography.bodySmall)
        }
        Switch(valore, onCambia, colors = SwitchDefaults.colors(checkedTrackColor = C.Indaco))
    }
}

@Composable
fun SpuntaTonda(fatto: Boolean, colore: Color = C.Verde, onClick: () -> Unit) {
    Box(
        Modifier.size(26.dp).clip(CircleShape).then(if (fatto) Modifier.background(colore) else Modifier.border(2.dp, C.Tenue.copy(alpha = .6f), CircleShape)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { if (fatto) Icon(Icons.Default.Check, tr("Done", "Fatto"), tint = Color.White, modifier = Modifier.size(17.dp)) }
}
