// LifeHub AI — Salute e benessere: abitudini quotidiane con serie, allenamenti e calorie. © Roberto Di Flumeri
package com.lifehub.ai.ui.schermate

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

private fun iconaAbitudine(t: TipoAbitudine) = when (t) {
    TipoAbitudine.ACQUA -> Icons.Filled.WaterDrop; TipoAbitudine.PASSI -> Icons.Filled.DirectionsWalk; TipoAbitudine.SONNO -> Icons.Filled.Bedtime
    TipoAbitudine.MEDITAZIONE -> Icons.Filled.SelfImprovement; TipoAbitudine.LETTURA -> Icons.Filled.MenuBook; TipoAbitudine.FRUTTA -> Icons.Filled.Eco
    TipoAbitudine.PERSONALIZZATA -> Icons.Filled.Star
}
private fun coloreAbitudine(t: TipoAbitudine) = when (t) {
    TipoAbitudine.ACQUA -> C.Ciano; TipoAbitudine.PASSI -> C.Verde; TipoAbitudine.SONNO -> C.Viola; TipoAbitudine.MEDITAZIONE -> C.Teal
    TipoAbitudine.LETTURA -> C.Arancio; TipoAbitudine.FRUTTA -> C.Verde; TipoAbitudine.PERSONALIZZATA -> C.Rosa
}
/** Passo dei pulsanti +/−: i passi vanno a 500 alla volta. */
private fun passo(a: Abitudine) = when { a.obiettivo >= 2000 -> 500; a.obiettivo >= 100 -> 10; else -> 1 }

@Composable
fun SaluteSchermata(vm: AppViewModel, indietro: () -> Unit) {
    val oggi by vm.oggi.collectAsState()
    val abitudini by vm.abitudini.collectAsState()
    val registro by vm.registro.collectAsState()
    val allenamenti by vm.allenamenti.collectAsState()
    var modAbitudine by remember { mutableStateOf<Abitudine?>(null) }
    var modAllenamento by remember { mutableStateOf<Allenamento?>(null) }
    var valoreDa by remember { mutableStateOf<Abitudine?>(null) }
    val settimana = Abitudini.completamentoSettimana(abitudini, registro, oggi)
    val minuti = Report.minutiAllenamentoSettimana(allenamenti, oggi)
    val kcal = allenamenti.filter { it.giorno > oggi.minusDays(7).toEpochDay() }.sumOf { it.kcal }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BarraTitolo(tr("Health and wellbeing", "Salute e benessere"), tr("Habits and workouts", "Abitudini e allenamenti"), indietro)
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Scheda(Modifier.weight(1f), padding = 12) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                            Anello(settimana / 100f, C.Rosa, Modifier.fillMaxSize(), 6f)
                            Text("$settimana%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(tr("Habits\nlast 7 days", "Abitudini\nultimi 7 giorni"), fontSize = 12.sp, color = C.Tenue, lineHeight = 15.sp)
                    }
                }
                Scheda(Modifier.weight(1f), padding = 12) {
                    Text("$minuti min", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = C.Verde)
                    Text(tr("of exercise in 7 days · ~$kcal kcal", "di allenamento in 7 giorni · ~$kcal kcal"), fontSize = 12.sp, color = C.Tenue, lineHeight = 15.sp)
                }
            }

            Sezione(tr("Today's habits", "Abitudini di oggi"), Icons.Filled.Favorite, tr("+ Add", "+ Aggiungi")) { modAbitudine = Abitudine(nome = "", tipo = TipoAbitudine.ACQUA, obiettivo = TipoAbitudine.ACQUA.obiettivoTipico) }
            if (abitudini.isEmpty()) Vuoto(Icons.Filled.Favorite, tr("Add a habit: water, steps, sleep, meditation…", "Aggiungi un'abitudine: acqua, passi, sonno, meditazione…"))
            abitudini.forEach { a ->
                val v = Abitudini.valore(registro, a.id, oggi)
                val serie = Abitudini.serie(a, registro, oggi)
                val col = coloreAbitudine(a.tipo)
                Scheda(Modifier.padding(bottom = 8.dp), padding = 12, onClick = { modAbitudine = a }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                            Anello(v.toFloat() / a.obiettivo, col, Modifier.fillMaxSize(), 5f)
                            Icon(iconaAbitudine(a.tipo), null, tint = col, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.nome, fontWeight = FontWeight.Medium)
                            Text("$v / ${a.obiettivo} ${a.unita}" + if (serie > 1) tr(" · 🔥 $serie days", " · 🔥 $serie giorni") else "", fontSize = 12.sp, color = if (v >= a.obiettivo) col else C.Tenue)
                        }
                        IconButton({ vm.registra(a, oggi, v - passo(a)) }, enabled = v > 0) { Icon(Icons.Filled.Remove, tr("Less", "Meno")) }
                        Text(v.toString(), fontWeight = FontWeight.Bold, modifier = Modifier.clickableNumero { valoreDa = a })
                        IconButton({ vm.registra(a, oggi, v + passo(a)) }) { Icon(Icons.Filled.Add, tr("More", "Più"), tint = col) }
                    }
                }
            }

            Sezione(tr("Workouts", "Allenamenti"), Icons.Filled.FitnessCenter, tr("+ Add", "+ Aggiungi")) { modAllenamento = Allenamento(tipo = TipoAllenamento.CAMMINATA, minuti = 30, giorno = oggi.toEpochDay()) }
            // minuti per giorno, ultimi 7 giorni
            val giorni = (6 downTo 0).map { oggi.minusDays(it.toLong()) }
            Scheda {
                GraficoBarre(giorni.map { g -> allenamenti.filter { it.giorno == g.toEpochDay() }.sumOf { it.minuti }.toFloat() },
                    giorni.map { Formati.giorniBrevi[it.dayOfWeek.value - 1] }, C.Verde, evidenzia = 6)
            }
            Spacer(Modifier.height(8.dp))
            if (allenamenti.isEmpty()) Vuoto(Icons.Filled.FitnessCenter, tr("No workouts recorded.", "Nessun allenamento registrato."))
            allenamenti.take(15).forEach { a ->
                Scheda(Modifier.padding(bottom = 6.dp), padding = 12, onClick = { modAllenamento = a }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconaTonda(Icons.Filled.FitnessCenter, C.Verde, 36)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.tipo.etichetta, fontWeight = FontWeight.Medium)
                            Text(Formati.relativo(LocalDate.ofEpochDay(a.giorno), oggi).replaceFirstChar { it.uppercase() } + (a.note?.let { " · $it" } ?: ""), fontSize = 12.sp, color = C.Tenue)
                        }
                        Text("${a.minuti} min · ${a.kcal} kcal", fontSize = 13.sp, color = C.Tenue)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    modAbitudine?.let { a ->
        var tipo by remember(a) { mutableStateOf(a.tipo) }
        var nome by remember(a) { mutableStateOf(a.nome) }
        var obiettivo by remember(a) { mutableStateOf(a.obiettivo.toString()) }
        var unita by remember(a) { mutableStateOf(a.unita) }
        Modulo(if (a.id == 0L) tr("New habit", "Nuova abitudine") else tr("Edit habit", "Modifica abitudine"), salvabile = (obiettivo.toIntOrNull() ?: 0) > 0, onChiudi = { modAbitudine = null },
            onElimina = if (a.id != 0L) ({ vm.elimina(a); modAbitudine = null }) else null,
            onSalva = { vm.salva(a.copy(tipo = tipo, nome = nome.trim().ifBlank { tipo.etichetta }, obiettivo = obiettivo.toInt(), unita = unita.trim().ifBlank { tipo.unita })); modAbitudine = null }) {
            Selettore(tr("Type", "Tipo"), TipoAbitudine.entries, tipo, { it.etichetta }) {
                tipo = it; obiettivo = it.obiettivoTipico.toString(); unita = it.unita
                if (nome.isBlank() || TipoAbitudine.entries.any { t -> t.etichetta == nome }) nome = it.etichetta
            }
            Campo(nome, { nome = it }, tr("Name", "Nome"), segnaposto = tipo.etichetta)
            Campo(obiettivo, { obiettivo = it.filter(Char::isDigit).take(6) }, tr("Daily target", "Obiettivo giornaliero"), numerico = true)
            Campo(unita, { unita = it }, tr("Unit", "Unità"))
        }
    }
    modAllenamento?.let { a ->
        var tipo by remember(a) { mutableStateOf(a.tipo) }
        var min by remember(a) { mutableStateOf(a.minuti.toString()) }
        var giorno by remember(a) { mutableStateOf(LocalDate.ofEpochDay(a.giorno)) }
        var note by remember(a) { mutableStateOf(a.note ?: "") }
        Modulo(if (a.id == 0L) tr("New workout", "Nuovo allenamento") else tr("Edit workout", "Modifica allenamento"), salvabile = (min.toIntOrNull() ?: 0) > 0, onChiudi = { modAllenamento = null },
            onElimina = if (a.id != 0L) ({ vm.elimina(a); modAllenamento = null }) else null,
            onSalva = { vm.salva(a.copy(tipo = tipo, minuti = min.toInt(), giorno = giorno.toEpochDay(), note = note.trim().ifBlank { null })); modAllenamento = null }) {
            Selettore(tr("Activity", "Attività"), TipoAllenamento.entries, tipo, { it.etichetta }) { tipo = it }
            Campo(min, { min = it.filter(Char::isDigit).take(4) }, tr("Duration (minutes)", "Durata (minuti)"), numerico = true)
            CampoData(tr("Day", "Giorno"), giorno, { if (it != null) giorno = it })
            Campo(note, { note = it }, tr("Notes (e.g. 5 km)", "Note (es. 5 km)"))
            Text(tr("Estimated calories: ~${(min.toIntOrNull() ?: 0) * tipo.kcalMinuto} kcal", "Calorie stimate: ~${(min.toIntOrNull() ?: 0) * tipo.kcalMinuto} kcal"), fontSize = 12.sp, color = C.Tenue)
        }
    }
    valoreDa?.let { a ->
        var testo by remember(a) { mutableStateOf(Abitudini.valore(registro, a.id, oggi).toString()) }
        Modulo(a.nome, onChiudi = { valoreDa = null }, onSalva = { vm.registra(a, oggi, testo.toIntOrNull() ?: 0); valoreDa = null }) {
            Campo(testo, { testo = it.filter(Char::isDigit).take(6) }, tr("Today's value (${a.unita})", "Valore di oggi (${a.unita})"), numerico = true)
        }
    }
}

private fun Modifier.clickableNumero(onClick: () -> Unit) = this.clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 4.dp)
