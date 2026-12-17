// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.coach

import com.scouttable.app.i18n.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.scouttable.app.data.PlayerDuplicates
import com.scouttable.app.data.Sport
import com.scouttable.app.data.coach.Coach
import com.scouttable.app.data.coach.CoachLookup
import com.scouttable.app.data.coach.CoachRecord
import com.scouttable.app.data.coach.rememberCoachRepository
import com.scouttable.app.ui.common.LoadingBar
import com.scouttable.app.ui.common.PlayerAvatar
import com.scouttable.app.ui.common.flagEmojiFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val WinGreen = Color(0xFF2E9E5B)
private val DrawGrey = Color(0xFF9AA0A6)
private val LossRed = Color(0xFFD64545)

private enum class CoachSort(private val labelF: () -> String) { VITTORIE({ tr("% wins", "% vittorie") }), PARTITE({ tr("Games", "Partite") }), NOME({ tr("Name", "Nome") }), REVISIONE({ tr("Next review", "Prossima revisione") })
    ;
    val label: String get() = labelF()
}

private const val DAY_MILLIS = 24L * 60 * 60 * 1000
/** Entro questa soglia la revisione è "imminente": indicatore ambra invece che grigio. */
private const val REVIEW_HINT_DAYS = 7
private val ReviewSoonColor = Color(0xFFF59E0B)

/**
 * Card "Allenatori" di calcio e basket: si incollano link Wikipedia (o nomi), l'app legge il
 * bilancio di carriera (partite, vinte, pareggiate, perse) e mostra le percentuali per allenatore.
 * Revisione: ogni scheda va riletta da Wikipedia 30 giorni dopo l'ultima lettura (indicatore sulla
 * card, ordine "Prossima revisione", pulsante "Revisiona" per tutte le scadute e notifica dal
 * controllo giornaliero); a fine revisione l'esito dice cosa è cambiato.
 */
@Composable
fun CoachScreen(sport: Sport, padding: PaddingValues) {
    val repository = rememberCoachRepository()
    val coaches by repository.observe(sport).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var text by rememberSaveable(sport) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf("") }
    var fraction by remember { mutableStateOf(0f) }
    var message by remember { mutableStateOf<String?>(null) }
    var sort by rememberSaveable { mutableStateOf(CoachSort.VITTORIE) }
    var toDelete by remember { mutableStateOf<Coach?>(null) }
    var query by rememberSaveable(sport) { mutableStateOf("") }
    val calcio = !sport.isBasket

    fun run(lines: List<String>, ids: List<String?> = lines.map { null }) {
        busy = true
        message = null
        scope.launch {
            val added = mutableListOf<String>()
            val updated = mutableListOf<String>()
            val unchanged = mutableListOf<String>()
            val failed = mutableListOf<String>()
            lines.forEachIndexed { i, line ->
                progress = tr("Searching ${i + 1}/${lines.size}: ${line.substringAfterLast("/wiki/").replace('_', ' ')}", "Ricerca ${i + 1}/${lines.size}: ${line.substringAfterLast("/wiki/").replace('_', ' ')}")
                fraction = i.toFloat() / lines.size
                val result = try {
                    CoachLookup.lookup(sport, line, ids[i])
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    CoachLookup.Result.NotFound(tr("error: ${e.message ?: e.javaClass.simpleName}", "errore: ${e.message ?: e.javaClass.simpleName}"))
                }
                when (val r = result) {
                    is CoachLookup.Result.Found -> {
                        val before = repository.save(r.coach)
                        when {
                            before == null -> added += r.coach.nome
                            sameRecord(before, r.coach) -> unchanged += r.coach.nome
                            else -> updated += "${r.coach.nome} (${changeSummary(before, r.coach, calcio)})"
                        }
                    }
                    is CoachLookup.Result.NotFound -> failed += "$line (${r.message})"
                }
                // Pausa tra una voce e l'altra: Wikipedia limita le raffiche di richieste.
                if (i < lines.lastIndex) delay(900)
            }
            busy = false
            message = buildString {
                if (added.isNotEmpty()) append(tr("Added: ${added.joinToString(", ")}", "Aggiunti: ${added.joinToString(", ")}"))
                if (updated.isNotEmpty()) { if (isNotEmpty()) append("\n"); append(tr("Updated: ${updated.joinToString("; ")}", "Aggiornati: ${updated.joinToString("; ")}")) }
                if (unchanged.isNotEmpty()) { if (isNotEmpty()) append("\n"); append(tr("Reviewed, nothing new: ${unchanged.joinToString(", ")}", "Revisionati, nessuna novità: ${unchanged.joinToString(", ")}")) }
                if (failed.isNotEmpty()) { if (isNotEmpty()) append("\n"); append(tr("Not found: ${failed.joinToString(", ")}", "Non trovati: ${failed.joinToString(", ")}")) }
            }
            if (added.isNotEmpty()) text = ""
        }
    }

    toDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(tr("Delete ${c.nome}?", "Eliminare ${c.nome}?")) },
            text = { Text(tr("The coach card is removed from the ${sport.label} list.", "La scheda dell'allenatore viene tolta dalla lista di ${sport.label}.")) },
            confirmButton = {
                TextButton(onClick = { scope.launch { repository.delete(c.id) }; toDelete = null }) {
                    Text(tr("Delete", "Elimina"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(tr("Cancel", "Annulla")) } },
        )
    }

    val sorted = when (sort) {
        CoachSort.VITTORIE -> coaches.sortedWith(compareByDescending<Coach> { it.percentualeVinte }.thenByDescending { it.partite })
        CoachSort.PARTITE -> coaches.sortedByDescending { it.partite }
        CoachSort.NOME -> coaches.sortedBy { it.nome.lowercase() }
        CoachSort.REVISIONE -> coaches.sortedWith(compareBy<Coach> { it.nextReviewAt }.thenBy { it.nome.lowercase() })
    }
    // Posto in classifica: per partite se si ordina per partite, altrimenti per % vittorie (anche
    // con l'ordine per nome o revisione e con la ricerca attiva il numero resta quello reale).
    val ranking = if (sort == CoachSort.PARTITE) sorted
        else coaches.sortedWith(compareByDescending<Coach> { it.percentualeVinte }.thenByDescending { it.partite })
    val rank = ranking.withIndex().associate { (i, c) -> c.id to i + 1 }
    val needle = PlayerDuplicates.normalizeName(query)
    val shown = if (needle.isEmpty()) sorted else sorted.filter {
        PlayerDuplicates.normalizeName("${it.nome} ${it.squadra} ${it.nazione}").contains(needle)
    }
    val now = System.currentTimeMillis()
    val due = coaches.filter { it.isDueForReview(now) && it.sourceUrl.isNotBlank() }

    LazyColumn(
        modifier = Modifier.padding(padding).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(tr("Coaches · ${sport.label}", "Allenatori · ${sport.label}"), style = MaterialTheme.typography.titleLarge)
            Text(
                if (calcio) tr("Paste the coaches' it.wikipedia links (or names), one per line: from the ", "Incolla i link it.wikipedia degli allenatori (o i nomi), uno per riga: dalla tabella ") +
                    tr("\"Statistiche da allenatore\" table the app reads games coached, won, drawn and lost in their career, club and national team.", "\"Statistiche da allenatore\" l'app legge partite allenate, vinte, pareggiate e perse in carriera, club e nazionale.")
                else tr("Paste the coaches' Wikipedia links (or names), one per line: from the \"Coaching record\" table ", "Incolla i link Wikipedia degli allenatori (o i nomi), uno per riga: dalla tabella \"Coaching record\" ") +
                    tr("of en.wikipedia the app reads wins and losses in the NBA (regular season and playoffs), EuroLeague, leagues, ", "di en.wikipedia l'app legge vittorie e sconfitte in NBA (stagione regolare e playoff), Eurolega, campionati, ") +
                    tr("national team and college; if missing it uses the it.wikipedia \"Statistiche\" table.", "nazionale e college; se manca usa la tabella \"Statistiche\" di it.wikipedia."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(tr("Wikipedia links or names, one per line", "Link Wikipedia o nomi, uno per riga")) },
                placeholder = {
                    Text(if (calcio) "https://it.wikipedia.org/wiki/Carlo_Ancelotti" else "https://en.wikipedia.org/wiki/Gregg_Popovich")
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(130.dp),
            )
            Button(
                onClick = { run(text.lines().map { it.trim() }.filter { it.isNotBlank() }.distinct()) },
                enabled = !busy && text.isNotBlank(),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text(tr("Add coaches", "Aggiungi allenatori")) }
            if (busy) LoadingBar(label = progress, progress = fraction, modifier = Modifier.padding(top = 12.dp))
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp)) }
        }

        if (due.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            tr("${due.size} coach${if (due.size == 1) "" else "es"} to review", "${due.size} allenator${if (due.size == 1) "e" else "i"} da revisionare"),
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            due.joinToString(", ") { it.nome },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 3, overflow = TextOverflow.Ellipsis,
                        )
                        Button(
                            onClick = { run(due.map { it.sourceUrl }, due.map { it.id }) },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        ) { Text(tr("Review (${due.size})", "Revisiona (${due.size})")) }
                    }
                }
            }
        }

        if (coaches.isNotEmpty()) {
            item {
                Text(tr("${coaches.size} coaches · sort:", "${coaches.size} allenatori · ordina:"), style = MaterialTheme.typography.labelMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    CoachSort.values().forEach { s ->
                        FilterChip(selected = sort == s, onClick = { sort = s }, label = { Text(s.label) })
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(tr("Search coach (name, team, country)", "Cerca allenatore (nome, squadra, nazione)")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = tr("Clear search", "Cancella ricerca"))
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
                if (needle.isNotEmpty()) {
                    Text(
                        if (shown.isEmpty()) tr("No coach found.", "Nessun allenatore trovato.") else
                            tr("${shown.size} of ${coaches.size} · ranking position by ", "${shown.size} di ${coaches.size} · posto in classifica per ") +
                                if (sort == CoachSort.PARTITE) "partite" else tr("% wins", "% vittorie"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        items(shown, key = { it.id }) { coach ->
            CoachCard(
                coach = coach,
                position = rank[coach.id] ?: 0,
                showDraws = calcio,
                enabled = !busy,
                onRefresh = { run(listOf(coach.sourceUrl), listOf(coach.id)) },
                onDelete = { toDelete = coach },
            )
        }

        if (coaches.isEmpty() && !busy) {
            item {
                Text(
                    tr("No coaches in the list.", "Nessun allenatore in lista."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
        item { Text("© Roberto Di Flumeri", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun CoachCard(
    coach: Coach,
    position: Int,
    showDraws: Boolean,
    enabled: Boolean,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by rememberSaveable(coach.id) { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$position", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(28.dp))
                PlayerAvatar(name = coach.nome, logoPath = coach.fotoUrl, size = 52.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(coach.nome, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val info = listOfNotNull(
                        coach.nazione.takeIf { it.isNotBlank() }?.let { "${flagEmojiFor(it)} $it".trim() },
                        coach.anno.takeIf { it > 0 }?.let { tr("born $it", "classe $it") },
                    ).joinToString(" · ")
                    if (info.isNotBlank()) Text(info, style = MaterialTheme.typography.bodySmall)
                    if (coach.squadra.isNotBlank()) {
                        Text(tr("Team: ${coach.squadra}", "Squadra: ${coach.squadra}"), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    CoachReviewHint(coach)
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat(tr("Games", "Partite"), coach.partite.toString(), MaterialTheme.colorScheme.onSurface)
                Stat(tr("Won", "Vinte"), coach.vinte.toString(), WinGreen)
                if (showDraws) Stat(tr("Drawn", "Pari"), coach.pareggiate.toString(), DrawGrey)
                Stat(tr("Lost", "Perse"), coach.perse.toString(), LossRed)
            }
            ResultBar(coach.vinte, if (showDraws) coach.pareggiate else 0, coach.perse, Modifier.padding(top = 10.dp))
            Text(
                buildString {
                    append(tr("Wins ${pct(coach.percentualeVinte)}", "Vittorie ${pct(coach.percentualeVinte)}"))
                    if (showDraws) append(tr(" · Draws ${pct(coach.percentualePareggi)}", " · Pareggi ${pct(coach.percentualePareggi)}"))
                    append(tr(" · Losses ${pct(coach.percentualePerse)}", " · Sconfitte ${pct(coach.percentualePerse)}"))
                },
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 6.dp),
            )

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                TextButton(onClick = { expanded = !expanded }) {
                    Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                    Text(if (showDraws) tr("By team", "Per squadra") else tr("By competition", "Per competizione"))
                }
                Spacer(Modifier.weight(1f))
                if (coach.sourceUrl.isNotBlank()) {
                    IconButton(onClick = { runCatching { uri.openUri(coach.sourceUrl) } }) {
                        Icon(Icons.Default.OpenInNew, contentDescription = tr("Open the Wikipedia article", "Apri la voce Wikipedia"))
                    }
                }
                IconButton(onClick = onRefresh, enabled = enabled && coach.sourceUrl.isNotBlank()) {
                    Icon(Icons.Default.Refresh, contentDescription = tr("Update from Wikipedia", "Aggiorna da Wikipedia"))
                }
                IconButton(onClick = onDelete, enabled = enabled) {
                    Icon(Icons.Default.Delete, contentDescription = tr("Delete coach", "Elimina allenatore"))
                }
            }
            if (expanded) {
                HorizontalDivider()
                coach.righeDettaglio.forEach { r -> DetailRow(r, showDraws) }
            }
        }
    }
}

/** Pallino + "Revisione tra N gg" / "Da revisionare", come sulle card dei giocatori. */
@Composable
private fun CoachReviewHint(coach: Coach) {
    val days = ((coach.nextReviewAt - System.currentTimeMillis() + DAY_MILLIS - 1) / DAY_MILLIS).toInt()
    val (label, color) = when {
        days <= 0 -> tr("To review", "Da revisionare") to MaterialTheme.colorScheme.error
        days == 1 -> tr("Review tomorrow", "Revisione domani") to ReviewSoonColor
        days <= REVIEW_HINT_DAYS -> tr("Review in $days d", "Revisione tra $days gg") to ReviewSoonColor
        else -> tr("Review in $days d", "Revisione tra $days gg") to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color)
        if (coach.updatedAt > 0) {
            Text(
                tr(" · read on ${SimpleDateFormat("dd/MM/yyyy", Locale.ITALIAN).format(Date(coach.updatedAt))}", " · letto il ${SimpleDateFormat("dd/MM/yyyy", Locale.ITALIAN).format(Date(coach.updatedAt))}"),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun sameRecord(a: Coach, b: Coach) =
    a.partite == b.partite && a.vinte == b.vinte && a.pareggiate == b.pareggiate && a.perse == b.perse &&
        a.squadra == b.squadra && a.dettaglio == b.dettaglio

/** Cosa è cambiato in revisione, es. "partite 1427→1440, vinte +8, squadra Real Madrid→Brasile". */
private fun changeSummary(before: Coach, after: Coach, showDraws: Boolean): String {
    val parts = mutableListOf<String>()
    fun delta(label: String, old: Int, new: Int) {
        if (old != new) parts += "$label $old→$new"
    }
    delta("partite", before.partite, after.partite)
    delta("vinte", before.vinte, after.vinte)
    if (showDraws) delta("pari", before.pareggiate, after.pareggiate)
    delta("perse", before.perse, after.perse)
    if (before.squadra != after.squadra && after.squadra.isNotBlank()) parts += tr("team ${before.squadra.ifBlank { "-" }}→${after.squadra}", "squadra ${before.squadra.ifBlank { "-" }}→${after.squadra}")
    return parts.joinToString(", ").ifEmpty { tr("details updated", "dettaglio aggiornato") }
}

@Composable
private fun Stat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Barra orizzontale: verde le vittorie, grigio i pareggi, rosso le sconfitte. */
@Composable
private fun ResultBar(w: Int, d: Int, l: Int, modifier: Modifier = Modifier) {
    val total = (w + d + l).coerceAtLeast(1)
    Row(modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.surface)) {
        if (w > 0) Box(Modifier.weight(w.toFloat() / total).fillMaxHeight().background(WinGreen))
        if (d > 0) Box(Modifier.weight(d.toFloat() / total).fillMaxHeight().background(DrawGrey))
        if (l > 0) Box(Modifier.weight(l.toFloat() / total).fillMaxHeight().background(LossRed))
    }
}

@Composable
private fun DetailRow(r: CoachRecord, showDraws: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(r.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            "${r.partite} G · ${r.vinte} V" + (if (showDraws) " · ${r.pareggiate} N" else "") + " · ${r.perse} P",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            if (r.partite > 0) pct(r.vinte * 100.0 / r.partite) else "-",
            style = MaterialTheme.typography.labelMedium, color = WinGreen, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(56.dp).padding(start = 8.dp),
        )
    }
}

private fun pct(v: Double) = String.format(Locale.ITALY, "%.1f%%", v)
