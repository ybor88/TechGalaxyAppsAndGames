// LifeHub AI — Task e progetti: attività con priorità, scadenze e filtri per progetto. © Roberto Di Flumeri
package com.lifehub.ai.ui.schermate

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifehub.ai.dominio.*
import com.lifehub.ai.ui.AppViewModel
import com.lifehub.ai.ui.C
import com.lifehub.ai.ui.componenti.*
import java.time.LocalDate
import com.lifehub.ai.i18n.tr

@Composable
fun AttivitaSchermata(vm: AppViewModel, indietro: () -> Unit) {
    val oggi by vm.oggi.collectAsState()
    val tutte by vm.attivita.collectAsState()
    var filtro by remember { mutableStateOf("aperte") }
    var progetto by remember { mutableStateOf("*") }
    var modifica by remember { mutableStateOf<Attivita?>(null) }
    val progetti = tutte.mapNotNull { it.progetto }.distinct().sorted()
    val lista = tutte.filter {
        (filtro == "tutte" || (filtro == "aperte" && !it.completata) || (filtro == "fatte" && it.completata)) && (progetto == "*" || it.progetto == progetto)
    }.let { l -> if (filtro == "fatte") l.sortedByDescending { it.completataIl } else l.sortedWith(compareBy<Attivita>({ it.completata }, { it.scadenza ?: Long.MAX_VALUE }, { -it.priorita.peso })) }
    val aperte = tutte.count { !it.completata }
    val ritardo = Report.inRitardo(tutte, oggi).size

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 90.dp)) {
            item { BarraTitolo(tr("Tasks", "Attività"), tr("$aperte to do", "$aperte da fare") + if (ritardo > 0) tr(" · $ritardo overdue", " · $ritardo in ritardo") else "", indietro) }
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Chips(listOf("aperte" to tr("To do", "Da fare"), "fatte" to tr("Completed", "Completate"), "tutte" to tr("All", "Tutte")), filtro) { filtro = it }
                    if (progetti.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Chips(listOf("*" to tr("All projects", "Tutti i progetti")) + progetti.map { it to it }, progetto) { progetto = it }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (lista.isEmpty()) Vuoto(Icons.Filled.TaskAlt, if (filtro == "aperte") tr("No tasks to do. Great job!", "Nessuna attività da fare. Ottimo lavoro!") else tr("No tasks.", "Nessuna attività."))
                }
            }
            items(lista, key = { it.id }) { a ->
                RigaAttivita(a, oggi, { vm.segna(a, !a.completata) }) { modifica = a }
            }
        }
        FloatingActionButton({ modifica = Attivita(titolo = "", progetto = progetto.takeIf { it != "*" }) }, Modifier.align(Alignment.BottomEnd).padding(18.dp),
            containerColor = C.Indaco, contentColor = Color.White) { Icon(Icons.Filled.Add, tr("New task", "Nuova attività")) }
    }
    modifica?.let { a ->
        ModuloAttivita(a, progetti, onSalva = { vm.salva(it); modifica = null }, onChiudi = { modifica = null },
            onElimina = if (a.id != 0L) ({ vm.elimina(a); modifica = null }) else null)
    }
}

private fun coloreP(p: Priorita) = when (p) { Priorita.ALTA -> C.Rosso; Priorita.MEDIA -> C.Arancio; Priorita.BASSA -> C.Teal }

@Composable
private fun RigaAttivita(a: Attivita, oggi: LocalDate, onSpunta: () -> Unit, onClick: () -> Unit) {
    Scheda(Modifier.padding(horizontal = 16.dp, vertical = 5.dp), padding = 12, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SpuntaTonda(a.completata, onClick = onSpunta)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(a.titolo, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = if (a.completata) C.Tenue else C.Testo, textDecoration = if (a.completata) TextDecoration.LineThrough else null)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    if (a.progetto != null) { Etichetta(a.progetto, C.Viola); Spacer(Modifier.width(6.dp)) }
                    if (!a.completata) { Etichetta(a.priorita.etichetta, coloreP(a.priorita)); Spacer(Modifier.width(6.dp)) }
                    val sc = a.scadenza
                    if (sc != null && !a.completata) {
                        val ritardo = sc < oggi.toEpochDay()
                        Icon(Icons.Filled.Schedule, null, tint = if (ritardo) C.Rosso else C.Tenue, modifier = Modifier.size(13.dp))
                        Text(" " + (if (ritardo) tr("overdue · ", "in ritardo · ") else "") + Formati.relativo(LocalDate.ofEpochDay(sc), oggi), fontSize = 12.sp, color = if (ritardo) C.Rosso else C.Tenue)
                    }
                    if (a.completata && a.completataIl != null) Text(tr("done ", "fatta ") + Formati.relativo(LocalDate.ofEpochDay(a.completataIl), oggi), fontSize = 12.sp, color = C.Tenue)
                }
            }
        }
    }
}

@Composable
private fun ModuloAttivita(iniziale: Attivita, progetti: List<String>, onSalva: (Attivita) -> Unit, onChiudi: () -> Unit, onElimina: (() -> Unit)?) {
    var titolo by remember { mutableStateOf(iniziale.titolo) }
    var progetto by remember { mutableStateOf(iniziale.progetto ?: "") }
    var priorita by remember { mutableStateOf(iniziale.priorita) }
    var scadenza by remember { mutableStateOf(iniziale.scadenza?.let { LocalDate.ofEpochDay(it) }) }
    var note by remember { mutableStateOf(iniziale.note ?: "") }
    Modulo(if (iniziale.id == 0L) tr("New task", "Nuova attività") else tr("Edit task", "Modifica attività"), salvabile = titolo.isNotBlank(), onChiudi = onChiudi, onElimina = onElimina, onSalva = {
        onSalva(iniziale.copy(titolo = titolo.trim(), progetto = progetto.trim().ifBlank { null }, priorita = priorita, scadenza = scadenza?.toEpochDay(), note = note.trim().ifBlank { null }))
    }) {
        Campo(titolo, { titolo = it }, tr("What do you need to do?", "Cosa devi fare?"))
        Campo(progetto, { progetto = it }, tr("Project (optional)", "Progetto (facoltativo)"), segnaposto = progetti.firstOrNull()?.let { tr("E.g. $it", "Es. $it") })
        if (progetti.isNotEmpty()) {
            Chips(progetti.map { it to it }, progetto) { progetto = it }
            Spacer(Modifier.height(8.dp))
        }
        Selettore(tr("Priority", "Priorità"), Priorita.entries.reversed(), priorita, { it.etichetta }) { priorita = it }
        CampoData(tr("Due date", "Scadenza"), scadenza, { scadenza = it }, facoltativa = true)
        Campo(note, { note = it }, tr("Notes", "Note"), righe = 2)
    }
}
