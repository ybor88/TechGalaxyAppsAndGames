// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.bestclub

import com.scouttable.app.i18n.tr

import com.scouttable.app.ui.common.GenderTabs
import com.scouttable.app.ui.common.ofGender
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scouttable.app.data.ClubCount
import com.scouttable.app.data.Player
import com.scouttable.app.data.Sport
import com.scouttable.app.data.rememberPlayerRepository
import com.scouttable.app.ui.common.PlayerAvatar
import com.scouttable.app.ui.ranking.TotalCountBadge
import com.scouttable.app.ui.theme.ScoutGradient

private const val MIN_BASKET_EFF = 16
// Basket regionale: l'Eff è stimato da playbasket (soprattutto punti a partita), più basso
// dell'Eff vero di Proballers, quindi la soglia è più bassa.
private const val MIN_REGIONAL_EFF = 10

private fun minEff(sport: Sport) = if (sport == Sport.BASKET_REGIONALE) MIN_REGIONAL_EFF else MIN_BASKET_EFF

/**
 * Chi conta per la classifica dei club: nel calcio solo i preferiti (stella); nel basket i
 * preferiti più i giocatori di livello (Eff medio di carriera, da Proballers, di almeno
 * [MIN_BASKET_EFF]).
 */
private fun isBestClubEligible(player: Player, sport: Sport): Boolean =
    player.star || (sport.isBasket && player.effMedio >= minEff(sport))

@Composable
fun BestClubScreen(sport: Sport, padding: PaddingValues) {
    val repository = rememberPlayerRepository()
    val allPlayers by repository.observePlayers(sport).collectAsState(initial = emptyList())
    var female by androidx.compose.runtime.saveable.rememberSaveable(sport) { mutableStateOf(false) }
    val players = remember(allPlayers, sport, female) { allPlayers.ofGender(female).filter { isBestClubEligible(it, sport) } }
    val clubs = remember(players) {
        players.groupingBy { it.carrieraMigliore }.eachCount()
            .map { (club, count) -> ClubCount(club, count) }
            .sortedWith(compareByDescending<ClubCount> { it.count }.thenBy { it.club })
    }
    var expanded by remember { mutableStateOf<String?>(null) }

    val maxCount = clubs.maxOfOrNull { it.count } ?: 1

    Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                tr("Ranking by best career / club", "Classifica per carriera migliore / club"),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TotalCountBadge(players.size)
        }
        com.scouttable.app.ui.common.LeagueBadges(sport, Modifier.padding(bottom = 6.dp))
        GenderTabs(female, { female = it }, modifier = Modifier.padding(bottom = 4.dp))
        // Le descrizioni scorrono con la lista: in orizzontale lo spazio sotto il titolo è poco.
        LazyColumn(modifier = Modifier.weight(1f)) {
            item(key = "intro") {
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    Text(
                        tr("${clubs.size} clubs, ${players.size} players in total", "${clubs.size} club, ${players.size} giocatori in totale"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        if (sport.isBasket) tr("Only starred players or with an average Eff of at least ${minEff(sport)}.", "Solo giocatori con la stella o con Eff medio di almeno ${minEff(sport)}.")
                        else tr("Only starred players.", "Solo giocatori con la stella."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (clubs.isEmpty()) {
                item(key = "empty") {
                    Text(
                        if (sport.isBasket) tr("No starred player or with an average Eff of at least ${minEff(sport)}.", "Nessun giocatore con la stella o con Eff medio di almeno ${minEff(sport)}.")
                        else tr("No starred players: add some to see the club ranking.", "Nessun giocatore con la stella: aggiungine qualcuno per vedere la classifica dei club."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(clubs, key = { it.club }) { clubCount ->
                    val fraction = clubCount.count.toFloat() / maxCount.toFloat()
                    val clubLogo = players.firstOrNull { it.carrieraMigliore == clubCount.club }?.logoPath
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                expanded = if (expanded == clubCount.club) null else clubCount.club
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PlayerAvatar(name = clubCount.club, logoPath = clubLogo, size = 28.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        com.scouttable.app.ui.common.PaeseClub.conBandiera(clubCount.club, sport.isBasket).ifBlank { tr("(not specified)", "(non specificato)") },
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(tr("${clubCount.count} players", "${clubCount.count} giocatori"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(ScoutGradient),
                                )
                            }

                            if (expanded == clubCount.club) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    players.filter { it.carrieraMigliore == clubCount.club }.forEach { p ->
                                        Text(
                                            "• ${p.nome} (${p.nazione})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
