// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.ui

import com.techgalaxy.soccermanager.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techgalaxy.soccermanager.data.Career
import com.techgalaxy.soccermanager.data.Formation
import com.techgalaxy.soccermanager.data.Mentality
import com.techgalaxy.soccermanager.data.Player
import com.techgalaxy.soccermanager.data.Role
import com.techgalaxy.soccermanager.game.Game
import com.techgalaxy.soccermanager.game.SQUAD_MAX
import com.techgalaxy.soccermanager.game.formatCoins
import com.techgalaxy.soccermanager.game.shortCoins

@Composable
fun PlayerRow(p: Player, c: Career, right: @Composable () -> Unit = {}, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(10.dp)).background(Pal.panel)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoleTag(p.role)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (p.clubId >= 0) Text("${p.number} ", color = Pal.sub, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(p.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (p.id in c.lineup && p.clubId == c.userClubId) Text("  ●", color = Pal.green, fontSize = 10.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Age ${p.age} · pot. ${p.potential}", "${p.age} anni · pot. ${p.potential}"), color = Pal.sub, fontSize = 11.sp)
                Spacer(Modifier.width(8.dp))
                Bar(p.fitness / 100f, if (p.fitness >= 70) Pal.green else if (p.fitness >= 50) Color(0xFFFFB74D) else Pal.red, Modifier.width(40.dp), 4.dp)
                if (p.goals > 0) Text("  ⚽${p.goals}", color = Pal.sub, fontSize = 11.sp)
            }
        }
        Text("★${p.rating}", color = ratingColor(p.rating), fontWeight = FontWeight.Black, fontSize = 16.sp)
        Spacer(Modifier.width(6.dp))
        right()
    }
}

@Composable
fun SquadTab(c: Career, ctl: Controller) {
    val squad = c.squad().sortedWith(compareBy<Player> { it.role.ordinal }.thenByDescending { it.rating })
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Squad · ${squad.size}/$SQUAD_MAX", "Rosa · ${squad.size}/$SQUAD_MAX"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text(tr("Squad value: ${shortCoins(squad.sumOf { Game.value(it) })} · Strength ★${Game.overall(c, c.userClubId)}", "Valore rosa: ${shortCoins(squad.sumOf { Game.value(it) })} · Forza ★${Game.overall(c, c.userClubId)}"), color = Pal.sub, fontSize = 12.sp)
                }
                Pill(tr("🛒 Market", "🛒 Mercato"), Pal.green) { ctl.page = Page.MARKET }
            }
            Text(tr("Tap a player to see details, train or sell him. ● = starter", "Tocca un giocatore per vederne i dettagli, allenarlo o venderlo. ● = titolare"), color = Pal.sub, fontSize = 12.sp)
        }
        Role.entries.forEach { role ->
            item { SectionTitle(role.plural) }
            items(squad.filter { it.role == role }, key = { it.id }) { p -> PlayerRow(p, c) { ctl.selectedPlayer = p.id } }
        }
        item { Footer() }
    }
}

@Composable
fun PlayerDialog(c: Career, ctl: Controller) {
    val p = c.player(ctl.selectedPlayer) ?: run { ctl.selectedPlayer = -1; return }
    var confirmSell by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = { ctl.selectedPlayer = -1 }, containerColor = Pal.panel,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Jersey(c.userClub.primary, c.userClub.secondary, p.number, 44.dp, p.role == Role.GK)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(p.name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text(tr("${p.role.label} · age ${p.age}", "${p.role.label} · ${p.age} anni"), color = Pal.sub, fontSize = 13.sp)
                }
            }
        },
        text = {
            Column {
                Info(tr("Rating", "Valutazione"), "★${p.rating}", ratingColor(p.rating))
                Info(tr("Potential", "Potenziale"), "★${p.potential}")
                Info(tr("Fitness", "Forma fisica"), "${p.fitness}%")
                Info(tr("Apps / Goals / Assists", "Presenze / Gol / Assist"), "${p.apps} / ${p.goals} / ${p.assists}")
                Info(tr("Training sessions done", "Allenamenti fatti"), "${p.trainedTimes}")
                Info(tr("Market value", "Valore di mercato"), formatCoins(Game.value(p)) + " 🪙")
                msg?.let { Text(it, color = Pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
                if (confirmSell) Text(tr("Confirm the sale for ${formatCoins(Game.sellPrice(p))} coins?", "Confermi la cessione per ${formatCoins(Game.sellPrice(p))} monete?"), color = Pal.red, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { msg = ctl.act { Game.train(it, p.id) } }) {
                    Text(tr("Train (${shortCoins(Game.trainingCost(p))})", "Allena (${shortCoins(Game.trainingCost(p))})"), color = Pal.green, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = {
                    if (!confirmSell) confirmSell = true
                    else {
                        val err = ctl.act { Game.sell(it, p.id) }
                        if (err == null) { ctl.selectedPlayer = -1; ctl.message(tr("${p.name} sold for ${formatCoins(Game.sellPrice(p))} coins", "${p.name} ceduto per ${formatCoins(Game.sellPrice(p))} monete")) }
                        else { msg = err; confirmSell = false }
                    }
                }) { Text(if (confirmSell) tr("Yes, sell", "Sì, vendi") else tr("Sell", "Vendi"), color = Pal.red, fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = { TextButton(onClick = { ctl.selectedPlayer = -1 }) { Text(tr("Close", "Chiudi"), color = Pal.sub) } },
    )
}

@Composable
private fun Info(label: String, value: String, color: Color = Color.White) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = Pal.sub, modifier = Modifier.weight(1f))
        Text(value, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun TacticsTab(c: Career, ctl: Controller) {
    var slot by remember { mutableIntStateOf(-1) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        item {
            SectionTitle(tr("Formation", "Modulo"))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Formation.entries.forEach { f ->
                    Pill(f.label, if (c.formation == f) Pal.gold else Pal.panelHi, if (c.formation == f) Color.Black else Color.White, Modifier.weight(1f)) {
                        ctl.act { it.formation = f; Game.autoLineup(it) }; slot = -1
                    }
                }
            }
            SectionTitle(tr("Mentality", "Mentalità"))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Mentality.entries.forEach { m ->
                    Pill(m.label, if (c.mentality == m) Pal.gold else Pal.panelHi, if (c.mentality == m) Color.Black else Color.White, Modifier.weight(1f)) {
                        ctl.act { it.mentality = m }
                    }
                }
            }
            Text(
                when (c.mentality) {
                    Mentality.ATTACKING -> tr("Attacking: you create more chances but concede more, and players tire faster.", "Offensiva: crei più occasioni ma ne concedi di più e i giocatori si stancano di più.")
                    Mentality.DEFENSIVE -> tr("Defensive: you concede little, but score less.", "Difensiva: concedi poco, ma segni meno.")
                    Mentality.BALANCED -> tr("Balanced: no particular risk.", "Equilibrata: nessun rischio particolare.")
                }, color = Pal.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp),
            )
            val (a, d) = Game.strength(c, c.userClubId)
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(tr("Attack ★${a.toInt()}", "Attacco ★${a.toInt()}"), Color(0xFFB71C1C))
                Pill(tr("Defence ★${d.toInt()}", "Difesa ★${d.toInt()}"), Color(0xFF0D47A1))
                Pill("Auto ✨", Pal.green) { ctl.act { Game.autoLineup(it) }; slot = -1 }
            }
            Text(if (slot < 0) tr("Tap a shirt to change the player in that position.", "Tocca una maglia per cambiare il giocatore in quella posizione.") else tr("Choose who plays as ${c.formation.slots[slot].role.label.lowercase()} (red = out of position)", "Scegli chi schierare come ${c.formation.slots[slot].role.label.lowercase()} (in rosso = fuori ruolo)"),
                color = if (slot < 0) Pal.sub else Pal.gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Pitch(c, highlight = slot, onSlot = { slot = if (slot == it) -1 else it })
        }
        if (slot >= 0) {
            val role = c.formation.slots[slot].role
            val list = c.squad().sortedWith(compareByDescending<Player> { it.role == role }.thenByDescending { Game.effective(it, role) })
            item { SectionTitle(tr("Choose for slot ${slot + 1}", "Scegli per lo slot ${slot + 1}")) }
            items(list, key = { it.id }) { p ->
                PlayerRow(p, c, right = {
                    Text(if (p.id == c.lineup.getOrNull(slot)) "✓" else "", color = Pal.green, fontWeight = FontWeight.Black)
                }) {
                    ctl.act {
                        val cur = it.lineup.indexOf(p.id)
                        val old = it.lineup[slot]
                        it.lineup[slot] = p.id
                        if (cur >= 0 && cur != slot) it.lineup[cur] = old
                    }
                    slot = -1
                }
            }
        }
        item { Footer() }
    }
}

@Composable
fun MarketPage(c: Career, ctl: Controller) {
    var info by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        SubHeader(tr("Market", "Mercato"), onBack = { ctl.page = Page.MAIN }) { Pill("🪙 ${formatCoins(c.coins)}") }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            item {
                Text(tr("New players arrive after every league matchday. To sell, tap one of your players on the Team screen.", "Nuovi giocatori arrivano dopo ogni giornata di campionato. Per vendere tocca un tuo giocatore nella schermata Squadra."),
                    color = Pal.sub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
            }
            items(Game.market(c).sortedByDescending { it.rating }, key = { it.id }) { p ->
                val price = Game.buyPrice(p)
                PlayerRow(p, c, right = {
                    Pill(shortCoins(price), if (c.coins >= price) Pal.green else Color(0xFF555F7A)) {
                        val err = ctl.act { Game.buy(it, p.id) }
                        info = err ?: tr("${p.name} is a new player in your team!", "${p.name} è un nuovo giocatore della tua squadra!")
                    }
                })
            }
            item { Footer() }
        }
    }
    info?.let { InfoDialog(tr("Market", "Mercato"), it) { info = null } }
}

@Composable
fun TrainingPage(c: Career, ctl: Controller) {
    var info by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        SubHeader(tr("Training", "Allenamento"), onBack = { ctl.page = Page.MAIN }) { Pill("🪙 ${shortCoins(c.coins)}  💎 ${c.gems}") }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            item {
                Panel(Modifier.fillMaxWidth()) {
                    Text(tr("Sessions left today: ${c.trainingLeft}", "Sessioni rimaste oggi: ${c.trainingLeft}"), color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Text(tr("Training a player helps him grow towards his potential. The further he is from it, the easier he improves. It costs coins and some fitness.", "Allenare un giocatore lo fa crescere verso il suo potenziale. Più è lontano dal potenziale, più è facile che migliori. Costa monete e un po' di forma fisica."),
                        color = Pal.sub, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill(tr("+1 session · 10 💎", "+1 sessione · 10 💎"), Pal.panelHi, modifier = Modifier.weight(1f)) { info = ctl.act { Game.buyTraining(it) } ?: tr("Extra session added", "Sessione extra aggiunta") }
                        Pill(tr("Fitness recovery · 15 💎", "Recupero forma · 15 💎"), Pal.panelHi, modifier = Modifier.weight(1f)) { info = ctl.act { Game.recovery(it) } ?: tr("The whole squad is at 100% fitness", "Tutta la rosa è al 100% di forma") }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            items(c.squad().sortedByDescending { it.potential - it.rating }, key = { it.id }) { p ->
                PlayerRow(p, c, right = {
                    Pill("+${(p.potential - p.rating).coerceAtLeast(0)} · ${shortCoins(Game.trainingCost(p))}",
                        if (c.trainingLeft > 0 && p.potential > p.rating) Pal.green else Color(0xFF555F7A)) {
                        info = ctl.act { Game.train(it, p.id) }
                    }
                }) { ctl.selectedPlayer = p.id }
            }
            item { Footer() }
        }
    }
    info?.let { InfoDialog(tr("Training", "Allenamento"), it) { info = null } }
}
