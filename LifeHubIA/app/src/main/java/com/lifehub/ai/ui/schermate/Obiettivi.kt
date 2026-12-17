// LifeHub AI — Obiettivi misurabili con avanzamento e scadenza. © Roberto Di Flumeri
package com.lifehub.ai.ui.schermate

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifehub.ai.dominio.*
import com.lifehub.ai.ui.AppViewModel
import com.lifehub.ai.ui.C
import com.lifehub.ai.ui.componenti.*
import java.time.LocalDate
import com.lifehub.ai.i18n.tr

/** 1850.0 → "1.850", 2.5 → "2,5". */
fun numero(v: Double): String = if (v == Math.floor(v)) Formati.euro((v * 100).toLong(), true).removeSuffix(" €") else "%.1f".format(v).replace('.', ',')

@Composable
fun ObiettiviSchermata(vm: AppViewModel, indietro: () -> Unit) {
    val oggi by vm.oggi.collectAsState()
    val obiettivi by vm.obiettivi.collectAsState()
    var modifica by remember { mutableStateOf<Obiettivo?>(null) }
    var progresso by remember { mutableStateOf<Obiettivo?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 90.dp)) {
            item { BarraTitolo(tr("Goals", "Obiettivi"), tr("${obiettivi.count { it.raggiunto }} of ${obiettivi.size} reached", "${obiettivi.count { it.raggiunto }} di ${obiettivi.size} raggiunti"), indietro) }
            if (obiettivi.isEmpty()) item { Box(Modifier.padding(16.dp)) { Vuoto(Icons.Filled.Flag, tr("Set a measurable target: save €1,000, run 100 km, read 12 books…", "Fissa un traguardo misurabile: risparmiare 1.000 €, correre 100 km, leggere 12 libri…")) } }
            items(obiettivi, key = { it.id }) { o ->
                val col = C.area(o.area)
                Scheda(Modifier.padding(horizontal = 16.dp, vertical = 5.dp), onClick = { modifica = o }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                            Anello(o.percentuale / 100f, col, Modifier.fillMaxSize(), 6f)
                            Text("${o.percentuale}%", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(o.titolo, style = MaterialTheme.typography.titleMedium)
                            Text("${numero(o.attuale)} / ${numero(o.traguardo)} ${o.unita}", color = C.Tenue, fontSize = 13.sp)
                            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Etichetta(o.area.etichetta, col)
                                if (o.raggiunto) { Spacer(Modifier.width(6.dp)); Etichetta(tr("Reached 🎉", "Raggiunto 🎉"), C.Verde) }
                                else o.scadenza?.let {
                                    val d = LocalDate.ofEpochDay(it)
                                    Text(tr("  by ", "  entro ") + Formati.dataLunga(d, oggi), fontSize = 12.sp, color = if (d.isBefore(oggi)) C.Rosso else C.Tenue)
                                }
                            }
                        }
                        if (!o.raggiunto) IconButton({ progresso = o }) { Icon(Icons.Filled.AddCircle, tr("Update progress", "Aggiorna avanzamento"), tint = col) }
                    }
                }
            }
        }
        FloatingActionButton({ modifica = Obiettivo(titolo = "", area = AreaObiettivo.PERSONALE, traguardo = 0.0) }, Modifier.align(Alignment.BottomEnd).padding(18.dp),
            containerColor = C.Indaco, contentColor = Color.White) { Icon(Icons.Filled.Add, tr("New goal", "Nuovo obiettivo")) }
    }

    modifica?.let { o ->
        var titolo by remember(o) { mutableStateOf(o.titolo) }
        var area by remember(o) { mutableStateOf(o.area) }
        var traguardo by remember(o) { mutableStateOf(if (o.traguardo > 0) numero(o.traguardo).replace(".", "") else "") }
        var attuale by remember(o) { mutableStateOf(numero(o.attuale).replace(".", "")) }
        var unita by remember(o) { mutableStateOf(o.unita) }
        var scadenza by remember(o) { mutableStateOf(o.scadenza?.let { LocalDate.ofEpochDay(it) }) }
        val t = traguardo.replace(',', '.').toDoubleOrNull()
        Modulo(if (o.id == 0L) tr("New goal", "Nuovo obiettivo") else tr("Edit goal", "Modifica obiettivo"), salvabile = titolo.isNotBlank() && t != null && t > 0, onChiudi = { modifica = null },
            onElimina = if (o.id != 0L) ({ vm.elimina(o); modifica = null }) else null,
            onSalva = {
                vm.salva(o.copy(titolo = titolo.trim(), area = area, traguardo = t ?: 1.0, attuale = attuale.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                    unita = unita.trim(), scadenza = scadenza?.toEpochDay()))
                modifica = null
            }) {
            Campo(titolo, { titolo = it }, tr("Goal", "Obiettivo"), segnaposto = tr("E.g. Emergency fund", "Es. Fondo emergenza"))
            Selettore(tr("Area", "Area"), AreaObiettivo.entries, area, { it.etichetta }) { area = it }
            Campo(traguardo, { traguardo = it }, tr("Target", "Traguardo"), numerico = true, segnaposto = tr("E.g. 3000", "Es. 3000"))
            Campo(attuale, { attuale = it }, tr("Current value", "Valore attuale"), numerico = true)
            Campo(unita, { unita = it }, tr("Unit (€, km, books…)", "Unità (€, km, libri…)"))
            CampoData(tr("By", "Entro il"), scadenza, { scadenza = it }, facoltativa = true)
        }
    }
    progresso?.let { o ->
        var testo by remember(o) { mutableStateOf("") }
        Modulo(tr("Update: ${o.titolo}", "Aggiorna: ${o.titolo}"), salvabile = testo.replace(',', '.').toDoubleOrNull() != null, onChiudi = { progresso = null }, onSalva = {
            vm.salva(o.copy(attuale = (o.attuale + (testo.replace(',', '.').toDoubleOrNull() ?: 0.0)).coerceAtLeast(0.0))); progresso = null
        }) {
            Text(tr("You're now at ${numero(o.attuale)} ${o.unita} of ${numero(o.traguardo)}.", "Ora sei a ${numero(o.attuale)} ${o.unita} su ${numero(o.traguardo)}."), color = C.Tenue)
            Spacer(Modifier.height(8.dp))
            Campo(testo, { testo = it }, tr("How much are you adding? (${o.unita})", "Quanto aggiungi? (${o.unita})"), numerico = true, segnaposto = tr("E.g. 50", "Es. 50"))
        }
    }
}
