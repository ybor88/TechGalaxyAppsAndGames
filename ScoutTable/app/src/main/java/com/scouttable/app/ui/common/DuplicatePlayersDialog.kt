// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.common

import com.scouttable.app.i18n.tr

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scouttable.app.data.DuplicateGroup
import com.scouttable.app.data.DuplicateReport
import com.scouttable.app.data.Player
import com.scouttable.app.data.Sport
import com.scouttable.app.data.rememberPlayerRepository
import kotlinx.coroutines.launch

/**
 * Bottone "Correggi lista" (icona copia) delle liste: dopo i duplicati completa anche gli stemmi
 * mancanti con quelli dei compagni dello stesso club ([com.scouttable.app.data.PlayerRepository.fixClubLogos]).
 * Duplicati: cerca le schede doppie di [sport], le mostra divise per
 * gruppo e chiede conferma. Niente viene eliminato senza conferma; per ogni gruppo si può scegliere
 * quale scheda tenere o escludere il gruppo. I possibili duplicati (nomi simili ma dati uguali)
 * partono non spuntati: si eliminano solo se l'utente li approva. Gli omonimi (stesso nome,
 * persone diverse) sono solo elencati. [onResult] riceve il messaggio dell'esito.
 */
@Composable
fun DuplicatePlayersButton(sport: Sport, onResult: (String) -> Unit) {
    val repository = rememberPlayerRepository()
    val scope = rememberCoroutineScope()
    var searching by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<DuplicateReport?>(null) }

    if (searching) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp).padding(2.dp), strokeWidth = 2.dp)
    } else {
        IconButton(onClick = {
            searching = true
            scope.launch {
                val found = repository.findDuplicates(sport)
                if (found.groups.isEmpty()) {
                    val fixed = repository.fixClubLogos(sport)
                    searching = false
                    onResult(tr("No duplicates found in ${sport.label}.", "Nessun duplicato trovato in ${sport.label}.") + homonymsMessage(found.homonyms.size) + logosMessage(fixed))
                } else {
                    searching = false
                    report = found
                }
            }
        }) {
            Icon(Icons.Default.ContentCopy, contentDescription = tr("Fix list: remove duplicates and complete the crests", "Correggi lista: elimina duplicati e completa gli stemmi"))
        }
    }

    report?.let { found ->
        DuplicatePlayersDialog(
            sport = sport,
            report = found,
            onConfirm = { confirmed ->
                report = null
                scope.launch {
                    val removed = repository.removeDuplicates(confirmed)
                    val fixed = repository.fixClubLogos(sport)
                    onResult(
                        (if (removed == 0) tr("No duplicates removed.", "Nessun duplicato eliminato.")
                        else tr("Removed $removed duplicates (${confirmed.size} ${if (confirmed.size == 1) "player" else "players"} merged).", "Eliminati $removed duplicati (${confirmed.size} ${if (confirmed.size == 1) "giocatore" else "giocatori"} unificati).")) +
                            logosMessage(fixed),
                    )
                }
            },
            onDismiss = {
                report = null
                onResult(tr("Duplicate removal cancelled, list unchanged.", "Eliminazione duplicati annullata, lista invariata."))
            },
        )
    }
}

@Composable
private fun DuplicatePlayersDialog(
    sport: Sport,
    report: DuplicateReport,
    onConfirm: (List<DuplicateGroup>) -> Unit,
    onDismiss: () -> Unit,
) {
    val groups = report.groups
    // Per ogni gruppo: incluso o no, e quale scheda tenere (di base la più completa).
    // I possibili duplicati partono esclusi: vanno approvati a mano.
    val excluded = remember(groups) {
        mutableStateListOf<Int>().apply { groups.forEachIndexed { i, g -> if (g.possible) add(i) } }
    }
    val keepIds = remember(groups) { mutableStateMapOf<Int, String>().apply { groups.forEachIndexed { i, g -> put(i, g.keepId) } } }
    val chosen = groups.indices.filter { it !in excluded }.map { groups[it].copy(keepId = keepIds.getValue(it)) }
    val toDelete = chosen.sumOf { it.remove.size }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Duplicates in ${sport.label}", "Duplicati in ${sport.label}")) },
        text = {
            Column {
                Text(
                    tr("Certain duplicates: ${report.sure.size} (already ticked). Possible duplicates: ${report.possible.size} ", "Duplicati certi: ${report.sure.size} (già spuntati). Possibili duplicati: ${report.possible.size} ") +
                        tr("(similar names but same data: not ticked, tick the ones to remove yourself). ", "(nomi simili ma dati uguali: non spuntati, spunta tu quelli da eliminare). ") +
                        tr("For each group the selected card is kept (tap another row to change it), the others ", "Per ogni gruppo resta la scheda selezionata (tocca un'altra riga per cambiarla), le altre ") +
                        tr("are deleted. Star, scouting and scouted-live move to the kept card.", "vengono eliminate. Stella, scouting e visionato passano alla scheda tenuta.") +
                        if (report.homonyms.isNotEmpty()) tr(" The namesakes at the bottom are different people and are left untouched.", " Gli omonimi in fondo sono persone diverse e non vengono toccati.") else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp).padding(top = 8.dp)) {
                    groups.forEachIndexed { i, g ->
                        if (i == report.sure.size && g.possible) item(key = "hp") {
                            SectionTitle(tr("Possible duplicates: to approve", "Possibili duplicati: da approvare"))
                        }
                        item(key = "g$i") {
                            val included = i !in excluded
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Checkbox(checked = included, onCheckedChange = { if (it) excluded.remove(i) else excluded.add(i) })
                                Column(Modifier.weight(1f)) {
                                    Text(g.keep.nome, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    if (g.possible) Text(
                                        if (included) tr("possible duplicate: approved", "possibile duplicato: approvato") else tr("possible duplicate: tick to approve", "possibile duplicato: spunta per approvare"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                    Text(g.reasons.joinToString(" · "), style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            g.players.forEach { p ->
                                val keep = keepIds[i] == p.id
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().clickable(enabled = included) { keepIds[i] = p.id }.padding(start = 12.dp),
                                ) {
                                    RadioButton(selected = keep, onClick = { keepIds[i] = p.id }, enabled = included)
                                    Column(Modifier.weight(1f)) {
                                        Text(describe(p), style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            if (!included) tr("untouched", "non toccato") else if (keep) "resta" else tr("to delete", "da eliminare"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                !included -> MaterialTheme.colorScheme.onSurfaceVariant
                                                keep -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.error
                                            },
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        }
                    }
                    if (report.homonyms.isNotEmpty()) {
                        item(key = "hh") { SectionTitle(tr("Namesakes: different people, left untouched", "Omonimi: persone diverse, non vengono toccati")) }
                        report.homonyms.forEachIndexed { h, list ->
                            item(key = "h$h") {
                                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Text(list.first().nome, style = MaterialTheme.typography.titleSmall)
                                    list.forEach { p ->
                                        Text("• " + describe(p), style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(chosen) }, enabled = toDelete > 0) {
                Text(if (toDelete == 1) tr("Delete 1 card", "Elimina 1 scheda") else tr("Delete $toDelete cards", "Elimina $toDelete schede"), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "Annulla")) } },
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

private fun homonymsMessage(n: Int): String = when (n) {
    0 -> ""
    1 -> tr(" 1 namesake recognised and kept separate.", " 1 omonimo riconosciuto e lasciato separato.")
    else -> tr(" $n namesakes recognised and kept separate.", " $n omonimi riconosciuti e lasciati separati.")
}

private fun logosMessage(fixed: Int): String = when (fixed) {
    0 -> ""
    1 -> tr(" Completed the crest of 1 player, taken from a teammate.", " Completato lo stemma di 1 giocatore preso da un compagno di squadra.")
    else -> tr(" Completed the crests of $fixed players, taken from teammates.", " Completati gli stemmi di $fixed giocatori presi da compagni di squadra.")
}

/** Riga di riconoscimento: anno, nazione, club, dati principali e fonte. */
private fun describe(p: Player): String = listOfNotNull(
    p.anno.takeIf { it != 0 }?.toString(),
    p.nazione.takeIf { it.isNotBlank() },
    p.ruolo.takeIf { it.isNotBlank() },
    p.carrieraMigliore.takeIf { it.isNotBlank() },
    p.presenze.takeIf { it > 0 }?.let { tr("$it apps", "$it pres.") },
    p.punteggio.takeIf { it > 0 }?.let { "$it ${if (p.sport.isBasket) "punti" else "gol"}" },
    p.stato.takeIf { it.isNotBlank() },
    p.proballersUrl?.takeIf { it.isNotBlank() }?.let { it.substringAfter("://").substringBefore('/') },
).joinToString(" · ").ifEmpty { tr("no data", "nessun dato") }
