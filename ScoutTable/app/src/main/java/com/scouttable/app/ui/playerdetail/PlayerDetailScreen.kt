// Copyright (c) Roberto Di Flumeri
package com.scouttable.app.ui.playerdetail

import com.scouttable.app.i18n.tr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scouttable.app.data.Player
import com.scouttable.app.data.Sport
import com.scouttable.app.data.YouthClub
import com.scouttable.app.data.decodeYouthClubs
import com.scouttable.app.data.lookup.isPortiere
import com.scouttable.app.data.lookup.normalizeForMatch
import com.scouttable.app.data.lookup.translateRole
import com.scouttable.app.data.rememberPlayerRepository
import com.scouttable.app.ui.common.EditPlayerDialog
import com.scouttable.app.ui.common.PaeseClub
import com.scouttable.app.ui.common.PlayerAvatar
import com.scouttable.app.ui.common.PlayerFlagIcons
import com.scouttable.app.ui.common.flagEmojiFor
import com.scouttable.app.ui.ranking.RankPosition
import com.scouttable.app.ui.ranking.rankPositionOf
import com.scouttable.app.ui.theme.ScoutGreen
import kotlin.math.round
import kotlinx.coroutines.launch

/**
 * Scheda completa di un giocatore: apre da [com.scouttable.app.ui.common.PlayerRow] (toccando la
 * riga in Lista/Revisione), sostituisce il vecchio comportamento di apertura diretta di
 * [EditPlayerDialog] (ora raggiungibile da qui con l'icona "modifica"). Mostra il "secondo logo"
 * (club/stagione con il rapporto/Eff migliore, vedi [com.scouttable.app.data.lookup.BestSpellPicker]
 * per il calcio), le giovanili e la Nazionale (calcio), Eff/minuti/college (basket).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerDetailScreen(sport: Sport, playerId: String, onBack: () -> Unit) {
    val repository = rememberPlayerRepository()
    val player by repository.observePlayer(sport, playerId).collectAsState(initial = null)
    // Aprire la scheda segna il giocatore come visionato (solo all'apertura, una volta).
    androidx.compose.runtime.LaunchedEffect(playerId) { repository.markVisionato(playerId) }
    // Tutta la lista dello sport: serve per la posizione in classifica (es. 14/230).
    val players by repository.observePlayers(sport).collectAsState(initial = emptyList())
    var showEditDialog by remember { mutableStateOf(false) }
    val current = player

    if (showEditDialog && current != null) {
        EditPlayerDialog(sport = sport, player = current, onDismiss = { showEditDialog = false })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(current?.nome ?: tr("Player", "Giocatore"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "Indietro"))
                    }
                },
                actions = {
                    IconButton(onClick = { showEditDialog = true }, enabled = current != null) {
                        Icon(Icons.Default.Edit, contentDescription = tr("Edit", "Modifica"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        if (current == null) {
            Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val rank = remember(current, players) { rankPositionOf(sport, current, players) }
            PlayerDetailContent(player = current, sport = sport, rank = rank, padding = padding)
        }
    }
}

@Composable
private fun PlayerDetailContent(player: Player, sport: Sport, rank: RankPosition?, padding: PaddingValues) {
    val giovanili = remember(player.giovanili) { decodeYouthClubs(player.giovanili) }
    val repository = rememberPlayerRepository()
    val scope = rememberCoroutineScope()
    // Colonna normale e non LazyColumn: l'avatar 3D non va ricaricato quando esce dallo schermo.
    Column(
        modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header(player, sport, rank)
        AvatarCard(player, sport, onAspetto = { json -> scope.launch { repository.setAspetto(player.id, json) } })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = player.visionatoVideo,
                onClick = { scope.launch { repository.setVisionatoVideo(player.id, !player.visionatoVideo) } },
                label = { Text(tr("🎬 Scouted on video", "🎬 Visionato in video")) },
            )
            FilterChip(
                selected = player.scouting,
                onClick = { scope.launch { repository.updatePlayer(player.copy(scouting = !player.scouting)) } },
                label = { Text("🔎 Scouting") },
            )
        }
        TwoLogoCard(player, sport)
        if (sport == Sport.CALCIO) {
            if (giovanili.isNotEmpty()) YouthClubsCard(giovanili)
            NazionaleCalcioCard(player)
        } else {
            BasketStatsCard(player)
            NazionaleBasketCard(player)
        }
    }
}

@Composable
private fun Header(player: Player, sport: Sport, rank: RankPosition?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PlayerAvatar(name = player.nome, logoPath = player.logoPath, size = 72.dp)
        Column(modifier = Modifier.padding(start = 16.dp)) {
            // Nome su tutta la larghezza, icone sulla riga sotto (come nelle card della lista).
            Text(player.nome, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (player.star || player.visionato || player.visionatoVideo || player.scouting) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { PlayerFlagIcons(player) }
            }
            val flag = flagEmojiFor(player.nazione)
            val ruoloIt = translateRole(player.ruolo, sport)
            val annoPart = if (player.anno > 0) "${player.anno}" else ""
            val nazionePart = if (player.nazione.isNotBlank()) {
                "${if (flag.isNotBlank()) "$flag " else ""}${player.nazione}"
            } else ""
            val parts = listOf(annoPart, nazionePart, ruoloIt).filter { it.isNotBlank() }
            Text(
                parts.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (player.stato.isNotBlank()) {
                Text(player.stato, style = MaterialTheme.typography.labelMedium, color = ScoutGreen)
            }
            // Posizione nella classifica dello sport (calcio: quella del ruolo) sul totale.
            if (rank != null) {
                Text(
                    tr("${rank.label} ranking: ${rank.position}/${rank.total}", "Classifica ${rank.label}: ${rank.position}/${rank.total}"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun TwoLogoCard(player: Player, sport: Sport) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            // Club della carriera migliore e del periodo migliore coincidono: un'unica colonna con
            // lo stemma e sotto le statistiche del periodo, invece di due stemmi uguali con le
            // statistiche solo sul secondo (o, con un nome scritto in modo leggermente diverso,
            // statistiche che sembravano mancare).
            val sameClub = player.secondLogoClub.isNotBlank() && player.carrieraMigliore.isNotBlank() &&
                normalizeForMatch(player.secondLogoClub) == normalizeForMatch(player.carrieraMigliore)
            LogoColumn(
                basket = sport.isBasket,
                club = player.carrieraMigliore,
                logoPath = player.logoPath ?: player.secondLogoPath.takeIf { sameClub },
                title = if (sameClub) tr("Career and best period", "Carriera e periodo migliore") else tr("Best career", "Carriera migliore"),
                subtitle = if (sameClub) secondLogoSubtitle(player, sport) else null,
            )
            if (player.secondLogoClub.isNotBlank() && !sameClub) {
                LogoColumn(
                    basket = sport.isBasket,
                    club = player.secondLogoClub,
                    logoPath = player.secondLogoPath,
                    title = tr("Best period", "Periodo migliore"),
                    subtitle = secondLogoSubtitle(player, sport),
                )
            }
        }
    }
}

private fun secondLogoSubtitle(player: Player, sport: Sport): String {
    if (sport.isBasket) {
        return listOf(player.secondLogoPeriodo, "Eff ${player.secondLogoEff}")
            .filter { it.isNotBlank() }
            .joinToString(" · ")
    }
    val isPortiereCalcio = isPortiere(player.ruolo)
    val golLabel = if (isPortiereCalcio) tr("goals conceded", "gol subiti") else "gol"
    return listOf(
        player.secondLogoPeriodo,
        tr("${player.secondLogoPresenze} apps, ${player.secondLogoGol} $golLabel", "${player.secondLogoPresenze} presenze, ${player.secondLogoGol} $golLabel"),
    ).filter { it.isNotBlank() }.joinToString(" · ")
}

@Composable
private fun RowScope.LogoColumn(basket: Boolean, club: String, logoPath: String?, title: String, subtitle: String?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
        PlayerAvatar(name = club, logoPath = logoPath, size = 64.dp)
        Text(
            PaeseClub.conBandiera(club, basket),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!subtitle.isNullOrBlank()) {
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun YouthClubsCard(giovanili: List<YouthClub>) {
    SectionCard(title = tr("Youth", "Giovanili")) {
        giovanili.forEach { club ->
            Text(
                "${PaeseClub.conBandiera(club.club, basket = false)} (${club.anni})",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun NazionaleCalcioCard(player: Player) {
    val isPortiereCalcio = isPortiere(player.ruolo)
    SectionCard(title = tr("National team", "Nazionale")) {
        if (player.presenzeNazionale <= 0) {
            Text(tr("No data", "Nessun dato"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            StatLine(tr("Appearances", "Presenze"), "${player.presenzeNazionale}")
            if (isPortiereCalcio) {
                StatLine(tr("Goals conceded", "Gol subiti"), "${player.golSubitiNazionale}")
            } else {
                StatLine(tr("Goals", "Gol"), "${player.punteggioNazionale}")
            }
        }
    }
}

@Composable
private fun BasketStatsCard(player: Player) {
    SectionCard(title = tr("Career statistics", "Statistiche di carriera")) {
        if (player.effMedio > 0) StatLine(tr("Average Eff", "Eff medio"), "${player.effMedio}")
        if (player.presenze > 0) {
            val mediaPunti = round(player.punteggio.toDouble() / player.presenze * 10) / 10
            StatLine(tr("Points average", "Media punti"), "$mediaPunti")
            if (player.minutiCarriera > 0) {
                val mediaMinuti = round(player.minutiCarriera.toDouble() / player.presenze * 10) / 10
                StatLine(tr("Minutes average", "Media minuti"), "$mediaMinuti")
            }
        }
        if (player.college.isNotBlank()) StatLine("College", player.college)
    }
}

@Composable
private fun NazionaleBasketCard(player: Player) {
    SectionCard(title = tr("National team", "Nazionale")) {
        if (player.presenzeNazionale <= 0) {
            Text(tr("No data", "Nessun dato"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            StatLine(tr("Appearances", "Presenze"), "${player.presenzeNazionale}")
            val mediaPunti = round(player.punteggioNazionale.toDouble() / player.presenzeNazionale * 10) / 10
            StatLine(tr("Points average", "Media punti"), "$mediaPunti")
            if (player.minutiNazionale > 0) {
                val mediaMinuti = round(player.minutiNazionale.toDouble() / player.presenzeNazionale * 10) / 10
                StatLine(tr("Minutes average", "Media minuti"), "$mediaMinuti")
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.padding(top = 8.dp))
            content()
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Bold)
    }
}
