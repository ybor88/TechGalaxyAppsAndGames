// LifeHub AI — Agenda intelligente: calendario mensile, impegni del giorno, ricorrenze e promemoria. © Roberto Di Flumeri
package com.lifehub.ai.ui.schermate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifehub.ai.dominio.*
import com.lifehub.ai.ui.AppViewModel
import com.lifehub.ai.ui.C
import com.lifehub.ai.ui.componenti.*
import java.time.LocalDate
import java.time.YearMonth
import com.lifehub.ai.i18n.tr

@Composable
fun AgendaSchermata(vm: AppViewModel, indietro: (() -> Unit)?) {
    val oggi by vm.oggi.collectAsState()
    val impegni by vm.impegni.collectAsState()
    var mese by remember { mutableStateOf(YearMonth.from(oggi)) }
    var scelto by remember { mutableStateOf(oggi) }
    var modifica by remember { mutableStateOf<Impegno?>(null) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            BarraTitolo(tr("Agenda", "Agenda"), tr("Events, recurrences and reminders", "Impegni, ricorrenze e promemoria"), indietro) {
                TextButton({ mese = YearMonth.from(oggi); scelto = oggi }) { Text(tr("Today", "Oggi"), color = C.Ciano) }
            }
            Column(Modifier.padding(horizontal = 16.dp)) {
                Scheda(padding = 12) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton({ mese = mese.minusMonths(1) }) { Icon(Icons.Filled.ChevronLeft, tr("Previous month", "Mese precedente")) }
                        Text(Formati.meseAnno(mese.atDay(1)), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        IconButton({ mese = mese.plusMonths(1) }) { Icon(Icons.Filled.ChevronRight, tr("Next month", "Mese successivo")) }
                    }
                    Row(Modifier.fillMaxWidth()) {
                        Formati.giorniBrevi.forEach { Text(it.take(1), Modifier.weight(1f), textAlign = TextAlign.Center, color = C.Tenue, fontSize = 12.sp) }
                    }
                    Spacer(Modifier.height(4.dp))
                    val primo = mese.atDay(1)
                    val vuoti = primo.dayOfWeek.value - 1
                    val celle = (List(vuoti) { null } + (1..mese.lengthOfMonth()).map { mese.atDay(it) })
                    celle.chunked(7).forEach { sett ->
                        Row(Modifier.fillMaxWidth()) {
                            for (k in 0 until 7) {
                                val g = sett.getOrNull(k)
                                Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                                    if (g != null) CellaGiorno(g, g == scelto, g == oggi, Ricorrenze.delGiorno(impegni, g)) { scelto = g }
                                }
                            }
                        }
                    }
                }
                val lista = Ricorrenze.delGiorno(impegni, scelto)
                Sezione(Formati.dataLunga(scelto, oggi).replaceFirstChar { it.uppercase() } + if (scelto == oggi) tr(" (today)", " (oggi)") else "", Icons.Filled.Event)
                if (lista.isEmpty()) Vuoto(Icons.Filled.EventAvailable, tr("No events. Tap + to add one.", "Nessun impegno. Tocca + per aggiungerne uno."))
                else Scheda(padding = 6) {
                    lista.forEach { i ->
                        val fatto = i.completatoIl(scelto.toEpochDay())
                        RigaImpegno(i, fatto, onSpunta = { vm.segna(i, scelto, !fatto) }, onClick = { modifica = i })
                    }
                }
                Sezione(tr("Next 7 days", "Prossimi 7 giorni"), Icons.Filled.DateRange)
                var vuota = true
                for (d in 1..7) {
                    val g = scelto.plusDays(d.toLong())
                    val l = Ricorrenze.delGiorno(impegni, g)
                    if (l.isEmpty()) continue
                    vuota = false
                    Text(Formati.dataLunga(g, oggi).replaceFirstChar { it.uppercase() }, color = C.Tenue, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
                    Scheda(padding = 4) { l.forEach { i -> RigaImpegno(i, i.completatoIl(g.toEpochDay()), onSpunta = { vm.segna(i, g, !i.completatoIl(g.toEpochDay())) }, onClick = { modifica = i }) } }
                }
                if (vuota) Text(tr("Nothing planned.", "Niente in programma."), color = C.Tenue, fontSize = 14.sp)
                Spacer(Modifier.height(90.dp))
            }
        }
        FloatingActionButton(
            { modifica = Impegno(titolo = "", giorno = scelto.toEpochDay(), minuti = 9 * 60) },
            Modifier.align(Alignment.BottomEnd).padding(18.dp), containerColor = C.Indaco, contentColor = Color.White,
        ) { Icon(Icons.Filled.Add, tr("New event", "Nuovo impegno")) }
    }

    modifica?.let { i ->
        ModuloImpegno(i, onSalva = { vm.salva(it); modifica = null }, onChiudi = { modifica = null },
            onElimina = if (i.id != 0L) ({ vm.elimina(i); modifica = null }) else null)
    }
}

@Composable
private fun CellaGiorno(g: LocalDate, scelto: Boolean, oggi: Boolean, impegni: List<Impegno>, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
            .then(if (scelto) Modifier.background(C.GradienteOrizz) else if (oggi) Modifier.border(1.5.dp, C.Ciano, RoundedCornerShape(10.dp)) else Modifier)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(g.dayOfMonth.toString(), fontSize = 14.sp, fontWeight = if (scelto || oggi) FontWeight.Bold else FontWeight.Normal, color = if (scelto) Color.White else C.Testo)
        Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            impegni.take(3).forEach { Box(Modifier.size(5.dp).clip(CircleShape).background(if (scelto) Color.White else C.categoria(it.categoria))) }
        }
    }
}

private val anticipi = listOf<Int?>(null, 0, 5, 15, 30, 60, 120, 60 * 24)
private fun nomeAnticipo(m: Int?) = when (m) {
    null -> tr("No reminder", "Nessun promemoria"); 0 -> tr("At the time of the event", "All'ora dell'impegno"); 60 -> tr("1 hour before", "1 ora prima"); 120 -> tr("2 hours before", "2 ore prima"); 60 * 24 -> tr("1 day before", "1 giorno prima"); else -> tr("$m minutes before", "$m minuti prima")
}

@Composable
fun ModuloImpegno(iniziale: Impegno, onSalva: (Impegno) -> Unit, onChiudi: () -> Unit, onElimina: (() -> Unit)? = null) {
    var titolo by remember { mutableStateOf(iniziale.titolo) }
    var giorno by remember { mutableStateOf(iniziale.data) }
    var minuti by remember { mutableStateOf(iniziale.minuti) }
    var durata by remember { mutableStateOf(iniziale.durataMinuti.toString()) }
    var categoria by remember { mutableStateOf(iniziale.categoria) }
    var luogo by remember { mutableStateOf(iniziale.luogo ?: "") }
    var note by remember { mutableStateOf(iniziale.note ?: "") }
    var promemoria by remember { mutableStateOf(iniziale.promemoria) }
    var ricorrenza by remember { mutableStateOf(iniziale.ricorrenza) }
    Modulo(if (iniziale.id == 0L) tr("New event", "Nuovo impegno") else tr("Edit event", "Modifica impegno"), salvabile = titolo.isNotBlank(), onChiudi = onChiudi, onElimina = onElimina, onSalva = {
        onSalva(iniziale.copy(titolo = titolo.trim(), giorno = giorno.toEpochDay(), minuti = minuti, durataMinuti = durata.toIntOrNull()?.coerceIn(5, 24 * 60) ?: 60,
            categoria = categoria, luogo = luogo.trim().ifBlank { null }, note = note.trim().ifBlank { null }, promemoria = promemoria, ricorrenza = ricorrenza))
    }) {
        Campo(titolo, { titolo = it }, tr("Title", "Titolo"), segnaposto = tr("E.g. Project meeting", "Es. Riunione di progetto"))
        CampoData(tr("Day", "Giorno"), giorno, { if (it != null) giorno = it })
        CampoOra(minuti, { minuti = it })
        if (minuti != null) Campo(durata, { durata = it.filter(Char::isDigit).take(4) }, tr("Duration (minutes)", "Durata (minuti)"), numerico = true)
        Selettore(tr("Category", "Categoria"), CategoriaImpegno.entries, categoria, { it.etichetta }) { categoria = it }
        Selettore(tr("Repeat", "Ripeti"), Ricorrenza.entries, ricorrenza, { it.etichetta }) { ricorrenza = it }
        Selettore(tr("Reminder", "Promemoria"), anticipi, promemoria, ::nomeAnticipo) { promemoria = it }
        Campo(luogo, { luogo = it }, tr("Place (optional)", "Luogo (facoltativo)"))
        Campo(note, { note = it }, tr("Notes", "Note"), righe = 2)
    }
}
