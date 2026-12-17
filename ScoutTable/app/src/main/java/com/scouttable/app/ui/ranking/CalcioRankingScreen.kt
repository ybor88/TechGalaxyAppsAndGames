package com.scouttable.app.ui.ranking

import com.scouttable.app.i18n.tr

import androidx.compose.ui.unit.dp
import com.scouttable.app.ui.common.GenderTabs
import com.scouttable.app.ui.common.ofGender
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.scouttable.app.data.Player
import com.scouttable.app.data.Sport
import com.scouttable.app.data.lookup.isCentrocampista
import com.scouttable.app.data.lookup.isDifensore
import com.scouttable.app.data.lookup.isPortiere
import com.scouttable.app.data.ranking.PlayerScoring
import com.scouttable.app.data.rememberPlayerRepository

/** I 4 ruoli calcio con classifica dedicata: vedi [matchesRuolo] per come un [Player.ruolo]
 *  grezzo viene assegnato a uno di questi. */
enum class CalcioRuoloFiltro(private val labelF: () -> String, private val subtitleF: () -> String) {
    ATTACCANTI(
        { tr("Forwards", "Attaccanti") },
        { tr("Sorted by career goal rate: total goals relative to total appearances ", "Ordinati per rendimento gol di carriera: gol totali rapportati alle presenze totali ") +
            tr("(not just the best season), strongest first.", "(non solo alla stagione migliore), dal più forte.") },
    ),
    CENTROCAMPISTI(
        { tr("Midfielders", "Centrocampisti") },
        { tr("Sorted by career goal rate: total goals relative to total appearances ", "Ordinati per rendimento gol di carriera: gol totali rapportati alle presenze totali ") +
            tr("(not just the best season), strongest first.", "(non solo alla stagione migliore), dal più forte.") },
    ),
    DIFENSORI(
        { tr("Defenders", "Difensori") },
        { tr("Sorted by total career appearances, plus the goal rate (same formula ", "Ordinati per presenze totali di carriera, con in più il rendimento gol (stessa formula ") +
            tr("as forwards and midfielders) as a bonus for attacking contribution.", "di attaccanti e centrocampisti) come bonus per il contributo offensivo.") },
    ),
    PORTIERI(
        { tr("Goalkeepers", "Portieri") },
        { tr("Sorted by career goalkeeper rating: ability to keep goals out relative to ", "Ordinati per rendimento portiere di carriera: capacità di non subire gol rapportata a ") +
            tr("total appearances and goals conceded, strongest first.", "presenze e gol subiti totali, dal più forte.") },
    ),
    ;
    val label: String get() = labelF()
    val subtitle: String get() = subtitleF()
}

// Stesso raggruppamento usato da PlayerScoring.calcioScore per la stella automatica: attaccanti
// (ATTACCANTI) è il bucket "tutto il resto" (comprende anche i ruoli non riconosciuti), coerente
// col fallback su goalScore in PlayerScoring.
internal fun matchesRuolo(filtro: CalcioRuoloFiltro, ruolo: String): Boolean = when (filtro) {
    CalcioRuoloFiltro.PORTIERI -> isPortiere(ruolo)
    CalcioRuoloFiltro.DIFENSORI -> isDifensore(ruolo)
    CalcioRuoloFiltro.CENTROCAMPISTI -> isCentrocampista(ruolo)
    CalcioRuoloFiltro.ATTACCANTI -> !isPortiere(ruolo) && !isDifensore(ruolo) && !isCentrocampista(ruolo)
}

internal fun scoreFor(filtro: CalcioRuoloFiltro, player: Player): Int = when (filtro) {
    CalcioRuoloFiltro.PORTIERI -> PlayerScoring.goalkeeperScore(player)
    CalcioRuoloFiltro.DIFENSORI -> PlayerScoring.defenderScore(player)
    CalcioRuoloFiltro.CENTROCAMPISTI, CalcioRuoloFiltro.ATTACCANTI -> PlayerScoring.goalScore(player)
}

// Per i difensori il valore primario mostrato è le presenze (il bonus rendimento gol è mostrato a
// parte, vedi bonusLineFor): la somma delle due è scoreFor, stesso schema dell'Eff+bonus NBA nel
// basket.
private fun primaryLineFor(filtro: CalcioRuoloFiltro, player: Player): String = when (filtro) {
    CalcioRuoloFiltro.DIFENSORI -> tr("${player.presenze} apps", "${player.presenze} presenze")
    CalcioRuoloFiltro.PORTIERI -> if (PlayerScoring.missingGoalsConceded(player)) {
        tr("Goals conceded missing: enter them from Edit player", "Gol subiti mancanti: inseriscili da Modifica giocatore")
    } else tr("Rating ${scoreFor(filtro, player)}", "Rendimento ${scoreFor(filtro, player)}")
    else -> tr("Rating ${scoreFor(filtro, player)}", "Rendimento ${scoreFor(filtro, player)}")
}

private fun bonusLineFor(filtro: CalcioRuoloFiltro, player: Player): String? {
    if (filtro != CalcioRuoloFiltro.DIFENSORI) return null
    val bonus = PlayerScoring.goalScore(player)
    return if (bonus > 0) tr("+$bonus goal rate", "+$bonus rendimento gol") else null
}

/** Classifica calcio per un singolo ruolo (vedi [CalcioRuoloFiltro]): stesso podio/lista della
 *  classifica basket ([RankingScreen]), formula di rendimento diversa per ruolo. */
@Composable
fun CalcioRankingScreen(filtro: CalcioRuoloFiltro, modifier: Modifier = Modifier, female: Boolean = false, onOpenPlayer: (String) -> Unit) {
    val repository = rememberPlayerRepository()
    val loadedPlayers by repository.observePlayers(Sport.CALCIO).collectAsState<List<Player>, List<Player>?>(initial = null)
    val players = loadedPlayers.orEmpty().ofGender(female)

    val ranked = remember(players, filtro) { calcioRanking(filtro, players) }

    PodiumRankingScreen(
        modifier = modifier,
        title = tr("${filtro.label} ranking · ${if (female) "women" else "men"}", "Classifica ${filtro.label} · ${if (female) "femminile" else "maschile"}"),
        subtitle = filtro.subtitle,
        emptyMessage = tr("No player in position ${filtro.label.lowercase()} with available statistics.", "Nessun giocatore in ruolo ${filtro.label.lowercase()} con statistiche disponibili."),
        ranked = ranked,
        loading = loadedPlayers == null,
        onOpenPlayer = onOpenPlayer,
        primaryLineOf = { primaryLineFor(filtro, it) },
        bonusLineOf = { bonusLineFor(filtro, it) },
    )
}

/** Le 4 classifiche calcio per ruolo, con un selettore in alto: tab unica "Classifica" nella
 *  bottom nav di [com.scouttable.app.ui.sporthome.SportHomeScreen] per il calcio, a differenza
 *  del basket che ha un'unica classifica (Eff medio) e non ha bisogno di sotto-tab. */
@Composable
fun CalcioRankingTabsScreen(padding: PaddingValues, onOpenPlayer: (String) -> Unit) {
    var selected by remember { mutableStateOf(CalcioRuoloFiltro.ATTACCANTI) }
    var female by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(padding).fillMaxSize()) {
        val entries = CalcioRuoloFiltro.entries
        ScrollableTabRow(selectedTabIndex = entries.indexOf(selected)) {
            entries.forEach { filtro ->
                Tab(
                    selected = filtro == selected,
                    onClick = { selected = filtro },
                    text = { Text(filtro.label) },
                )
            }
        }
        GenderTabs(female, { female = it }, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
        CalcioRankingScreen(
            filtro = selected,
            modifier = Modifier.weight(1f),
            female = female,
            onOpenPlayer = onOpenPlayer,
        )
    }
}
