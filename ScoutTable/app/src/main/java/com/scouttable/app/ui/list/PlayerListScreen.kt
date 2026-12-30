// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.list

import com.scouttable.app.i18n.tr

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.scouttable.app.data.importexport.PlayerCsvExport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import com.scouttable.app.ui.ranking.rankChangeMessage
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import com.scouttable.app.data.Player
import com.scouttable.app.data.ReviewPrefs
import com.scouttable.app.data.Sport
import com.scouttable.app.data.lookup.PlayerLookupService
import com.scouttable.app.data.rememberPlayerRepository
import com.scouttable.app.ui.common.DuplicatePlayersButton
import com.scouttable.app.ui.common.EditPlayerDialog
import com.scouttable.app.ui.common.LoadingBar
import com.scouttable.app.ui.common.PlayerFiltersPanel
import com.scouttable.app.data.isFemale
import com.scouttable.app.ui.common.PlayerRow
import com.scouttable.app.ui.common.rememberPlayerFilterState
import com.scouttable.app.ui.ranking.rankPositions
import com.scouttable.app.ui.review.PendingUpdate
import com.scouttable.app.ui.review.applyAcceptedChanges
import com.scouttable.app.ui.review.PlayerDiffDialog
import com.scouttable.app.ui.review.playerChanges
import kotlinx.coroutines.launch

@Composable
fun PlayerListScreen(sport: Sport, padding: PaddingValues, onOpenPlayer: (String) -> Unit) {
    val repository = rememberPlayerRepository()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // null = lettura dal database ancora in corso (diverso da "lista vuota"): mostra la barra di
    // caricamento invece del messaggio "Nessun giocatore".
    val loadedPlayers by repository.observePlayers(sport).collectAsState<List<Player>, List<Player>?>(initial = null)
    val loading = loadedPlayers == null
    val players = loadedPlayers.orEmpty()
    var showAddDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    // Aggiornamento del singolo giocatore dal link salvato: id in ricerca, poi le differenze da
    // confermare (stessa finestra della Revisione), poi l'esito.
    var refreshingId by remember { mutableStateOf<String?>(null) }
    var pendingRefresh by remember { mutableStateOf<PendingUpdate?>(null) }
    var refreshMessage by remember { mutableStateOf<String?>(null) }

    // Esporta CSV: l'intera lista dello sport (non solo i giocatori filtrati), nel file scelto dall'utente.
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PlayerCsvExport.MIME_TYPE)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val esito = runCatching {
                val all = repository.exportPlayers(sport)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(PlayerCsvExport.build(sport, all).toByteArray(Charsets.UTF_8)) }
                        ?: error("stream")
                }
                all.size
            }
            refreshMessage = esito.fold(
                { n -> tr("CSV exported: $n ${sport.label} players.", "CSV esportato: $n giocatori di ${sport.label}.") },
                { tr("CSV export failed, try again.", "Esportazione CSV non riuscita, riprova.") },
            )
        }
    }

    /** Rifà la ricerca con il link della fonte salvato (Wikipedia, FBref, Proballers, RealGM,
     *  playbasket...) o, se manca, per nome e anno di nascita. */
    fun refreshPlayer(player: Player) {
        if (refreshingId != null) return
        refreshingId = player.id
        refreshMessage = null
        scope.launch {
            val result = PlayerLookupService.lookupWithRetry(
                player.nome,
                sport,
                existingId = player.id,
                extraUrl = player.proballersUrl,
                expectedYear = player.anno.takeIf { it != 0 },
            )
            refreshingId = null
            if (result is PlayerLookupService.LookupResult.Found) {
                val (existing, updated) = repository.previewUpdate(sport, result.row)
                pendingRefresh = PendingUpdate(existing ?: player, updated, playerChanges(existing ?: player, updated, sport))
            } else {
                val reason = (result as? PlayerLookupService.LookupResult.Error)?.message
                // Non trovato (non un errore di rete): il turno di revisione passa al prossimo in fila.
                if (reason == null && player.needsReview) repository.releaseReviewTurn(player.id)
                refreshMessage = "${player.nome}: " + (reason ?: if (player.proballersUrl.isNullOrBlank()) tr("not found searching by name", "non trovato cercando per nome") else tr("not found from the saved link", "non trovato dal link salvato")) + tr(", data unchanged.", ", dati invariati.")
            }
        }
    }

    pendingRefresh?.let { (player, updated, changes) ->
        PlayerDiffDialog(
            playerName = player.nome,
            changes = changes,
            onAccept = { accepted ->
                pendingRefresh = null
                scope.launch {
                    val playersBefore = repository.exportPlayers(sport)
                    val saved = applyAcceptedChanges(player, updated, changes, accepted)
                    repository.updatePlayer(saved)
                    // Nuova posizione in classifica (basket e calcio), poi la scheda aggiornata.
                    val rankText = rankChangeMessage(sport, player, playersBefore, saved, repository.exportPlayers(sport))
                    Toast.makeText(context, rankText, Toast.LENGTH_LONG).show()
                    val outcome = if (changes.isEmpty()) tr("${player.nome}: already up to date, no data changed.", "${player.nome}: già aggiornato, nessun dato cambiato.")
                    else if (accepted.isEmpty()) tr("${player.nome}: no change accepted, data unchanged.", "${player.nome}: nessuna modifica accettata, dati invariati.")
                    else tr("${player.nome} updated (${accepted.size} ${if (accepted.size == 1) "field changed" else "fields changed"}).", "${player.nome} aggiornato (${accepted.size} ${if (accepted.size == 1) "dato cambiato" else "dati cambiati"}).")
                    refreshMessage = "$outcome $rankText"
                    onOpenPlayer(saved.id)
                }
            },
            titlePrefix = tr("Update", "Aggiorna"),
            onDismiss = {
                pendingRefresh = null
                if (player.needsReview) scope.launch { repository.releaseReviewTurn(player.id) }
                refreshMessage = tr("${player.nome}: update cancelled, data unchanged.", "${player.nome}: aggiornamento annullato, dati invariati.")
            },
        )
    }

    if (showAddDialog) {
        EditPlayerDialog(sport = sport, player = null, onDismiss = { showAddDialog = false })
    }
    // Svuotare la lista è irreversibile: richiede sempre conferma esplicita prima di procedere.
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(tr("Clear the list?", "Svuotare la lista?")) },
            text = { Text(tr("All ${players.size} ${sport.label} players will be deleted. This cannot be undone.", "Verranno eliminati tutti i ${players.size} giocatori di ${sport.label}. L'operazione non è reversibile.")) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repository.deleteAllPlayers(sport) }
                    showClearConfirm = false
                }) { Text(tr("Clear", "Svuota")) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(tr("Cancel", "Annulla")) }
            },
        )
    }

    val filters = rememberPlayerFilterState()
    // Ordine della lista: per nome (come arriva dal database) o per prossima revisione, dalla più
    // imminente: prima chi è già in Revisione, poi gli attivi per data, in fondo chi non ne avrà.
    var byNextReview by rememberSaveable(sport) { mutableStateOf(false) }
    // Settore: null = tutti, false = maschile, true = femminile.
    var female by rememberSaveable(sport) { mutableStateOf<Boolean?>(null) }
    val filtered by remember(players) {
        derivedStateOf {
            val list = players.filter { filters.matches(it) && (female == null || it.isFemale == female) }
            if (!byNextReview) list
            else list.sortedWith(compareBy<Player> { nextReviewSortKey(it) }.thenBy { it.nome.lowercase() })
        }
    }
    // Posizione in classifica calcolata su tutta la lista, non solo sui giocatori filtrati.
    val ranks = remember(players, sport) { rankPositions(sport, players) }

    Box(modifier = Modifier.padding(padding).fillMaxSize()) {
    // Filtri e intestazione scorrono insieme alla lista (un'unica LazyColumn): con il telefono in
    // orizzontale, fissi in alto occupavano tutta l'altezza e la lista restava bloccata.
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        item(key = "progress") { ScoutingProgress(players = players, modifier = Modifier.padding(top = 16.dp)) }
        item(key = "filters") { PlayerFiltersPanel(state = filters, players = players, modifier = Modifier.padding(top = 16.dp)) }
        item(key = "gender") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                FilterChip(selected = female == null, onClick = { female = null }, label = { Text(tr("All", "Tutti")) })
                Spacer(modifier = Modifier.width(8.dp))
                FilterChip(selected = female == false, onClick = { female = false }, label = { Text(tr("♂ Men", "♂ Maschile")) })
                Spacer(modifier = Modifier.width(8.dp))
                FilterChip(selected = female == true, onClick = { female = true }, label = { Text(tr("♀ Women", "♀ Femminile")) })
            }
        }

        item(key = "summary") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    tr("${filtered.size} players · sorted by ${if (byNextReview) "next review" else "name"} · ", "${filtered.size} giocatori · ordinati per ${if (byNextReview) "prossima revisione" else "nome"} · ") +
                        tr("tap a player to open it", "tocca un giocatore per aprirlo"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (players.size > 1) {
                    DuplicatePlayersButton(sport = sport, onResult = { refreshMessage = it })
                }
                if (players.isNotEmpty()) {
                    IconButton(onClick = { csvLauncher.launch(PlayerCsvExport.fileName(sport)) }) {
                        Icon(Icons.Default.FileDownload, contentDescription = tr("Export CSV", "Esporta CSV"))
                    }
                    IconButton(onClick = { showClearConfirm = true }) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = tr("Clear list", "Svuota lista"),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        item(key = "sort") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Sort:", "Ordina:"), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(end = 8.dp))
                FilterChip(selected = !byNextReview, onClick = { byNextReview = false }, label = { Text(tr("Name", "Nome")) })
                Spacer(modifier = Modifier.width(8.dp))
                FilterChip(selected = byNextReview, onClick = { byNextReview = true }, label = { Text(tr("Next review", "Prossima revisione")) })
            }
        }

        refreshMessage?.let { msg ->
            item(key = "refresh_message") {
                Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 8.dp))
            }
        }

        if (loading) {
            item(key = "loading") {
                LoadingBar(label = tr("Loading ${sport.label} list…", "Caricamento lista di ${sport.label}…"), modifier = Modifier.padding(top = 16.dp))
            }
        } else if (filtered.isEmpty()) {
            item(key = "empty") {
                Text(
                    tr("No players. Use \"Generate\" to import a list.", "Nessun giocatore. Usa \"Genera\" per importare una lista."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                )
            }
        } else {
            items(filtered, key = { it.id }) { player ->
                PlayerRow(
                    player = player,
                    sport = sport,
                    onClick = { onOpenPlayer(player.id) },
                    showReviewHint = true,
                    rank = ranks[player.id],
                    // Per tutti: con il link della fonte salvato si rilegge quella pagina, senza
                    // (giocatori inseriti a mano o prima che il link venisse salvato) si cerca per
                    // nome e anno. Prima l'icona compariva solo a chi aveva il link.
                    onRefresh = { refreshPlayer(player) },
                    refreshing = refreshingId == player.id,
                )
            }
            // Spazio per non far coprire l'ultima riga dal bottone "+".
            item(key = "fab_spacer") { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = tr("Add player", "Aggiungi giocatore"))
        }
    }
}

/** Chiave per l'ordine "Prossima revisione": già in Revisione, poi per data, poi chi non sarà mai revisionato. */
private fun nextReviewSortKey(player: Player): Long = when {
    player.needsReview -> Long.MIN_VALUE
    else -> ReviewPrefs.nextReviewAt(player) ?: Long.MAX_VALUE
}
