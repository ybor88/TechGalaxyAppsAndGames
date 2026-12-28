package com.scouttable.app.ui.ranking

import com.scouttable.app.i18n.tr

import androidx.compose.ui.unit.dp
import androidx.compose.runtime.setValue
import com.scouttable.app.ui.common.GenderTabs
import com.scouttable.app.ui.common.ofGender
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.scouttable.app.data.Player
import com.scouttable.app.data.Sport
import com.scouttable.app.data.ranking.PlayerScoring
import com.scouttable.app.data.rememberPlayerRepository

/**
 * Classifica basket per Eff medio di carriera (coefficiente Proballers, media su tutte le
 * stagioni, non l'Eff della singola stagione migliore usata per il "secondo logo") più bonus NBA/WNBA
 * (vedi [PlayerScoring.basketScore]): ordine decrescente, podio oro/argento/bronzo per i primi
 * tre, lista semplice dal quarto posto in poi. Richiesta esplicitamente solo per il basket — il
 * calcio ha le sue 4 classifiche per ruolo, vedi [CalcioRankingScreen].
 *
 * Chi ha la squadra in NBA o WNBA riceve +5 sull'Eff medio come bonus (mostrato in verde separatamente
 * dall'Eff, così si distingue subito quanto viene dal bonus): a parità di Eff medio questo fa
 * salire prima in classifica chi gioca in NBA/WNBA, ed è anche il valore usato per l'ordinamento in
 * generale, non solo negli spareggi.
 */
@Composable
fun RankingScreen(padding: PaddingValues, onOpenPlayer: (String) -> Unit, sport: Sport = Sport.BASKET) {
    val repository = rememberPlayerRepository()
    val loadedPlayers by repository.observePlayers(sport).collectAsState<List<Player>, List<Player>?>(initial = null)
    var female by androidx.compose.runtime.saveable.rememberSaveable(sport) { androidx.compose.runtime.mutableStateOf(false) }
    val players = loadedPlayers.orEmpty().ofGender(female)

    val ranked = remember(players) { basketRanking(players) }

    androidx.compose.foundation.layout.Column(modifier = Modifier.padding(padding)) {
    GenderTabs(female, { female = it }, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
    PodiumRankingScreen(
        modifier = Modifier.weight(1f),
        title = tr("Ranking by average Eff · ${if (female) "women" else "men"}", "Classifica per Eff medio · ${if (female) "femminile" else "maschile"}"),
        subtitle = tr("Players sorted by average career efficiency (Eff) plus NBA/WNBA bonus, ", "Giocatori ordinati per coefficiente di efficienza medio di carriera (Eff) più bonus NBA/WNBA, ") +
            tr("strongest first. Available only for players with a pasted Proballers URL.", "dal più forte. Disponibile solo per chi ha l'URL Proballers incollato."),
        emptyMessage = tr("No player with average Eff available.", "Nessun giocatore con Eff medio disponibile."),
        ranked = ranked,
        loading = loadedPlayers == null,
        onOpenPlayer = onOpenPlayer,
        primaryLineOf = { "Eff ${it.effMedio}" },
        bonusLineOf = { if (PlayerScoring.isInNba(it)) "+${PlayerScoring.nbaBonus(it)} bonus ${PlayerScoring.bonusLeagueLabel(it)}" else null },
    )
    }
}
