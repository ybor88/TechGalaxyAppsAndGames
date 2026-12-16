// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.ui

import com.techgalaxy.soccermanager.i18n.LanguageSwitch
import com.techgalaxy.soccermanager.i18n.tr
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techgalaxy.soccermanager.R
import com.techgalaxy.soccermanager.data.Career
import com.techgalaxy.soccermanager.game.CUP_AFTER_ROUND
import com.techgalaxy.soccermanager.game.CUP_STAGES
import com.techgalaxy.soccermanager.game.EVENT_GEMS
import com.techgalaxy.soccermanager.game.EVENT_STRENGTH
import com.techgalaxy.soccermanager.game.Game
import com.techgalaxy.soccermanager.game.Names
import com.techgalaxy.soccermanager.game.RIVALS_PER_DAY

// ---------------- Classifiche ----------------

@Composable
fun TablesTab(c: Career) {
    var sub by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(tr("League", "Campionato"), tr("Cup", "Coppa"), tr("Top scorers", "Marcatori"), tr("Stats", "Statistiche")).forEachIndexed { i, t ->
                Pill(t, if (sub == i) Pal.gold else Pal.panelHi, if (sub == i) Color.Black else Color.White, Modifier.weight(1f), fontSize = 12) { sub = i }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            when (sub) {
                0 -> LeagueTable(c)
                1 -> CupView(c)
                2 -> Scorers(c)
                else -> Stats(c)
            }
            Footer()
        }
    }
}

@Composable
private fun LeagueTable(c: Career) {
    Text(tr("Season ${c.season} · Matchday ${(c.round - 1).coerceAtMost(c.totalRounds)}/${c.totalRounds}", "Stagione ${c.season} · Giornata ${(c.round - 1).coerceAtMost(c.totalRounds)}/${c.totalRounds}"), color = Pal.sub, fontSize = 12.sp)
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
        Text("#", color = Pal.sub, fontSize = 12.sp, modifier = Modifier.width(22.dp))
        Text(tr("Team", "Squadra"), color = Pal.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
        listOf(tr("P", "G"), tr("W", "V"), tr("D", "N"), tr("L", "P"), tr("GD", "DR"), tr("PTS", "PT")).forEachIndexed { i, h -> Text(h, color = Pal.sub, fontSize = 12.sp, modifier = Modifier.width(if (i >= 4) 32.dp else 24.dp), textAlign = TextAlign.Center) }
    }
    Game.standings(c).forEachIndexed { i, r ->
        val club = c.club(r.clubId)
        val me = r.clubId == c.userClubId
        Row(
            Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(8.dp))
                .background(if (me) Color(0x66FFC83D) else if (i == 0) Color(0x332ECC40) else Pal.panel).padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${i + 1}", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
            Badge(club.primary, club.secondary, club.badge, club.short, 22.dp)
            Spacer(Modifier.width(6.dp))
            Text(club.name, color = Color.White, fontWeight = if (me) FontWeight.Black else FontWeight.Normal, fontSize = 13.sp,
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            listOf(r.p, r.w, r.d, r.l).forEach { Text("$it", color = Color.White, fontSize = 13.sp, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center) }
            Text("${if (r.gd > 0) "+" else ""}${r.gd}", color = Color.White, fontSize = 13.sp, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
            Text("${r.pts}", color = Pal.gold, fontWeight = FontWeight.Black, fontSize = 14.sp, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
        }
    }
    SectionTitle(tr("Latest results", "Ultimi risultati"))
    val last = c.fixtures.filter { it.played }.maxOfOrNull { it.round }
    if (last == null) Text(tr("The league hasn't started yet.", "Il campionato non è ancora iniziato."), color = Pal.sub, fontSize = 13.sp)
    else c.fixtures.filter { it.round == last }.forEach { f ->
        Text(tr("MD", "G") + "$last · ${c.club(f.home).name} ${f.homeGoals}-${f.awayGoals} ${c.club(f.away).name}",
            color = if (f.home == c.userClubId || f.away == c.userClubId) Pal.gold else Pal.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 1.dp))
    }
}

@Composable
private fun CupView(c: Career) {
    Text(tr("16-team knockout cup, single legs (a draw goes to penalties).", "Coppa a eliminazione diretta tra 16 squadre, in gara secca (in caso di pareggio si va ai rigori)."), color = Pal.sub, fontSize = 12.sp)
    for (stage in 0..3) {
        val ties = c.cup.filter { it.stage == stage }
        SectionTitle(tr("${CUP_STAGES[stage]} · after matchday ${CUP_AFTER_ROUND[stage]}", "${CUP_STAGES[stage]} · dopo la giornata ${CUP_AFTER_ROUND[stage]}"))
        if (ties.isEmpty()) { Text(tr("To be decided", "Da definire"), color = Pal.sub, fontSize = 13.sp); continue }
        ties.forEach { t ->
            val mine = t.home == c.userClubId || t.away == c.userClubId
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(8.dp))
                    .background(if (mine) Color(0x66FFC83D) else Pal.panel).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val h = c.club(t.home); val a = c.club(t.away)
                Text(h.name, color = if (t.winner == t.home) Pal.green else Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.End, maxLines = 1)
                Text(if (t.winner >= 0) "  ${t.homeGoals}-${t.awayGoals}${if (t.penalties) "*" else ""}  " else "  vs  ", color = Pal.gold, fontWeight = FontWeight.Black)
                Text(a.name, color = if (t.winner == t.away) Pal.green else Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
            }
        }
    }
    Text(tr("* = decided on penalties", "* = deciso ai rigori"), color = Pal.sub, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun Scorers(c: Career) {
    val list = Game.topScorers(c)
    if (list.isEmpty()) { Text(tr("No goals yet this season.", "Ancora nessun gol in questa stagione."), color = Pal.sub); return }
    list.forEachIndexed { i, p ->
        val club = c.club(p.clubId)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(8.dp))
                .background(if (p.clubId == c.userClubId) Color(0x66FFC83D) else Pal.panel).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${i + 1}", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
            Badge(club.primary, club.secondary, club.badge, club.short, 22.dp)
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(p.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(club.name, color = Pal.sub, fontSize = 11.sp)
            }
            Text("⚽ ${p.goals}", color = Pal.gold, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(10.dp))
            Text("🅰 ${p.assists}", color = Color.White)
        }
    }
}

@Composable
private fun Stats(c: Career) {
    val m = c.matches.coerceAtLeast(1)
    Panel(Modifier.fillMaxWidth()) {
        Text(tr("Advanced stats · ${c.userClub.name}", "Statistiche avanzate · ${c.userClub.name}"), color = Color.White, fontWeight = FontWeight.Black)
        Text(tr("League and cup, season ${c.season}", "Campionato e coppa, stagione ${c.season}"), color = Pal.sub, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        StatRow(tr("Matches played", "Partite giocate"), "${c.matches}")
        StatRow(tr("Wins / Draws / Losses", "Vittorie / Pareggi / Sconfitte"), "${c.wins} / ${c.draws} / ${c.losses}")
        StatRow(tr("Win percentage", "Percentuale vittorie"), "${c.wins * 100 / m}%")
        StatRow(tr("Goals scored / conceded", "Gol fatti / subiti"), "${c.goalsFor} / ${c.goalsAgainst}")
        StatRow(tr("Avg goals scored", "Media gol fatti"), String.format(java.util.Locale.ITALY, "%.2f", c.goalsFor.toDouble() / m))
        StatRow(tr("Avg goals conceded", "Media gol subiti"), String.format(java.util.Locale.ITALY, "%.2f", c.goalsAgainst.toDouble() / m))
        StatRow(tr("Shots taken / faced", "Tiri fatti / subiti"), "${c.shotsFor} / ${c.shotsAgainst}")
        StatRow(tr("Finishing accuracy", "Precisione realizzativa"), if (c.shotsFor > 0) "${c.goalsFor * 100 / c.shotsFor}%" else "-")
        StatRow(tr("Average possession", "Possesso medio"), if (c.matches > 0) "${c.possessionSum / m}%" else "-")
        StatRow(tr("Clean sheets", "Porta inviolata"), "${c.cleanSheets}")
        StatRow(tr("Team strength", "Forza squadra"), "★${Game.overall(c, c.userClubId)}")
    }
    SectionTitle(tr("Squad standouts", "Migliori della rosa"))
    val squad = c.squad()
    squad.maxByOrNull { it.goals }?.takeIf { it.goals > 0 }?.let { StatRow(tr("Top scorer", "Capocannoniere"), "${it.name} (${it.goals})") }
    squad.maxByOrNull { it.assists }?.takeIf { it.assists > 0 }?.let { StatRow(tr("Top assister", "Assist-man"), "${it.name} (${it.assists})") }
    squad.maxByOrNull { it.rating }?.let { StatRow(tr("Strongest player", "Giocatore più forte"), "${it.name} ★${it.rating}") }
    squad.filter { it.age <= 21 }.maxByOrNull { it.potential }?.let { StatRow(tr("Best prospect", "Miglior talento"), tr("${it.name} (pot. ${it.potential})", "${it.name} (pot. ${it.potential})")) }
    if (c.trophies.isNotEmpty()) {
        SectionTitle(tr("Trophy cabinet", "Bacheca"))
        c.trophies.forEach { Text("🏆 $it", color = Pal.gold, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, color = Pal.sub, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

// ---------------- Altro ----------------

@Composable
fun MoreTab(c: Career, ctl: Controller) {
    var confirmReset by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            LanguageSwitch(accent = Pal.gold, onAccent = Color.Black, background = Pal.panel)
        }
        Spacer(Modifier.height(4.dp))
        MenuEntry("🎯", tr("Daily missions", "Missioni giornaliere"), tr("${c.missions.count { it.done && !it.claimed }} rewards to claim", "${c.missions.count { it.done && !it.claimed }} premi da riscattare")) { ctl.page = Page.MISSIONS }
        MenuEntry("⚔", tr("Rivals challenges", "Sfide Rivals"), tr("Challenge other managers · ${c.rivalsLeft}/$RIVALS_PER_DAY today", "Sfida altri manager · ${c.rivalsLeft}/$RIVALS_PER_DAY oggi")) { ctl.page = Page.RIVALS }
        MenuEntry("⭐", tr("Special events", "Eventi speciali"), "${Game.eventName(c)} · ${if (Game.eventActive(c)) tr("Round", "Turno") + " ${c.eventStage + 1}/3" else tr("Completed", "Completato")}") { ctl.page = Page.EVENTS }
        MenuEntry("🛒", tr("Market", "Mercato"), tr("Buy new players", "Compra nuovi giocatori")) { ctl.page = Page.MARKET }
        MenuEntry("🏋", tr("Training", "Allenamento"), tr("Develop your squad", "Fai crescere la tua rosa")) { ctl.page = Page.TRAINING }
        MenuEntry("❓", tr("How to play", "Come si gioca"), tr("Quick guide", "Guida rapida")) { ctl.page = Page.HOWTO }
        SectionTitle(tr("Trophy cabinet", "Bacheca trofei"))
        Panel(Modifier.fillMaxWidth()) {
            if (c.trophies.isEmpty()) Text(tr("No trophies... yet! Win the league or the cup.", "Nessun trofeo... ancora! Vinci campionato o coppa."), color = Pal.sub, fontSize = 13.sp)
            c.trophies.forEach { Text("🏆 $it", color = Pal.gold, fontWeight = FontWeight.Bold) }
            Text(tr("Rivals wins: ${c.rivalsWins}", "Vittorie Rivals: ${c.rivalsWins}"), color = Pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        }
        SectionTitle(tr("News", "Notizie"))
        Panel(Modifier.fillMaxWidth()) {
            c.news.take(12).forEach { Text("• ${it.text}", color = Pal.sub, fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp)) }
        }
        Spacer(Modifier.height(12.dp))
        BigButton(tr("New career", "Nuova carriera"), Modifier.fillMaxWidth(), color = Color(0xFF8E2424)) { confirmReset = true }
        Footer()
    }
    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false }, containerColor = Pal.panel,
        title = { Text(tr("Start over?", "Ricominciare?"), color = Color.White, fontWeight = FontWeight.Black) },
        text = { Text(tr("You'll delete the ${c.userClub.name} career and create a new team. This can't be undone.", "Cancelli la carriera di ${c.userClub.name} e crei una nuova squadra. L'operazione non si può annullare."), color = Pal.sub) },
        confirmButton = { TextButton(onClick = { confirmReset = false; ctl.reset() }) { Text(tr("Yes, start over", "Sì, ricomincia"), color = Pal.red, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(tr("Cancel", "Annulla"), color = Pal.sub) } },
    )
}

@Composable
private fun MenuEntry(icon: String, title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(Pal.panel)
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, fontSize = 24.sp, modifier = Modifier.width(40.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Black)
            Text(sub, color = Pal.sub, fontSize = 12.sp)
        }
        Text("›", color = Pal.sub, fontSize = 24.sp)
    }
}

@Composable
fun MissionsPage(c: Career, ctl: Controller) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SubHeader(tr("Daily missions", "Missioni giornaliere"), onBack = { ctl.page = Page.MAIN })
        Column(Modifier.padding(horizontal = 12.dp)) {
            Text(tr("New missions every day. Complete them and claim coins, gems and XP.", "Nuove missioni ogni giorno. Completale e riscatta monete, gemme e XP."), color = Pal.sub, fontSize = 12.sp)
            c.missions.forEachIndexed { i, m ->
                Panel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.label, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(tr("Reward: ${com.techgalaxy.soccermanager.game.formatCoins(m.coins)} 🪙 + ${m.gems} 💎 + 50 XP", "Premio: ${com.techgalaxy.soccermanager.game.formatCoins(m.coins)} 🪙 + ${m.gems} 💎 + 50 XP"), color = Pal.sub, fontSize = 12.sp)
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Bar(m.progress / m.target.toFloat(), Pal.green, Modifier.weight(1f), 6.dp)
                                Text("  ${m.progress}/${m.target}", color = Color.White, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        when {
                            m.claimed -> Pill(tr("✓ Done", "✓ Fatto"), Color(0xFF555F7A))
                            m.done -> Pill(tr("Claim", "Riscatta"), Pal.green) { ctl.message(ctl.act { Game.claim(it, i) } ?: tr("Reward claimed!", "Premio riscattato!")) }
                            else -> Pill(tr("In progress", "In corso"), Pal.panelHi)
                        }
                    }
                }
            }
        }
        Footer()
    }
}

@Composable
fun RivalsPage(c: Career, ctl: Controller) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SubHeader("Rivals", onBack = { ctl.page = Page.MAIN }) { Pill("⚔ ${c.rivalsLeft}/$RIVALS_PER_DAY") }
        Column(Modifier.padding(horizontal = 12.dp)) {
            Panel(Modifier.fillMaxWidth()) {
                Text(tr("Your Rivals points: ${c.rivalsPoints}", "I tuoi punti Rivals: ${c.rivalsPoints}"), color = Pal.gold, fontWeight = FontWeight.Black, fontSize = 18.sp)
                Text(tr("Challenge other managers' teams: win +25 points, draw +5, loss -15. You get $RIVALS_PER_DAY challenges a day.", "Sfida le squadre degli altri manager: vittoria +25 punti, pareggio +5, sconfitta -15. Hai $RIVALS_PER_DAY sfide al giorno."),
                    color = Pal.sub, fontSize = 12.sp)
            }
            SectionTitle(tr("Challengers", "Sfidanti"))
            c.rivals.sortedBy { it.strength }.forEach { r ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(10.dp)).background(Pal.panel).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Badge(r.primary, r.secondary, r.badge, r.short, 36.dp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.manager, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("${r.club} · ★${r.strength}", color = Pal.sub, fontSize = 12.sp)
                    }
                    Pill(tr("Challenge", "Sfida"), if (c.rivalsLeft > 0) Pal.red else Color(0xFF555F7A)) {
                        if (c.rivalsLeft > 0) ctl.showMatch(ctl.act { Game.playRival(it, r.id) })
                        else ctl.message(tr("No challenges left today: come back tomorrow!", "Sfide finite per oggi: torna domani!"))
                    }
                }
            }
            SectionTitle(tr("Rivals ranking", "Classifica Rivals"))
            Game.rivalsRanking(c).forEachIndexed { i, (name, pts) ->
                val me = name.startsWith(tr("You ·", "Tu ·"))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (me) Color(0x66FFC83D) else Color.Transparent).padding(6.dp)) {
                    Text("${i + 1}. $name", color = Color.White, fontWeight = if (me) FontWeight.Black else FontWeight.Normal, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text("$pts", color = Pal.gold, fontWeight = FontWeight.Bold)
                }
            }
        }
        Footer()
    }
}

@Composable
fun EventsPage(c: Career, ctl: Controller) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SubHeader(tr("Special events", "Eventi speciali"), onBack = { ctl.page = Page.MAIN })
        Column(Modifier.padding(horizontal = 12.dp)) {
            Panel(Modifier.fillMaxWidth(), color = Color(0xFF3A1D6E)) {
                Text("⭐ ${Game.eventName(c)}", color = Pal.gold, fontWeight = FontWeight.Black, fontSize = 20.sp)
                Text(tr("Event of the week: clear 3 rounds against the All Stars and win gems. Resets every Monday.", "Evento della settimana: supera 3 turni contro le All Stars e vinci gemme. Si rinnova ogni lunedì."), color = Pal.sub, fontSize = 13.sp)
            }
            for (i in EVENT_STRENGTH.indices) {
                val done = c.eventStage > i
                val current = c.eventStage == i
                Panel(Modifier.fillMaxWidth().padding(vertical = 4.dp), color = if (current) Pal.panelHi else Pal.panel) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (done) "✅" else if (current) "▶" else "🔒", fontSize = 22.sp, color = Pal.green, modifier = Modifier.width(36.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tr("Round", "Turno") + " ${i + 1} · ${listOf(tr("All Stars Bronze", "All Stars Bronzo"), tr("All Stars Silver", "All Stars Argento"), tr("All Stars Gold", "All Stars Oro"))[i]}", color = Color.White, fontWeight = FontWeight.Bold)
                            Text(tr("Strength ★${EVENT_STRENGTH[i].toInt()} · Reward ${EVENT_GEMS[i]} 💎", "Forza ★${EVENT_STRENGTH[i].toInt()} · Premio ${EVENT_GEMS[i]} 💎"), color = Pal.sub, fontSize = 12.sp)
                        }
                        if (current) Pill(tr("Play", "Gioca"), Pal.green) { ctl.showMatch(ctl.act { Game.playEvent(it) }) }
                    }
                }
            }
            if (!Game.eventActive(c)) Text(tr("Event completed! 🎉 Come back next week for a new event.", "Evento completato! 🎉 Torna la prossima settimana per un nuovo evento."), color = Pal.green, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp))
        }
        Footer()
    }
}

@Composable
fun HowToPage(ctl: Controller) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SubHeader(tr("How to play", "Come si gioca"), onBack = { ctl.page = Page.MAIN })
        Column(Modifier.padding(horizontal = 12.dp)) {
            listOf(
                tr("1 · Create your team", "1 · Crea la tua squadra") to tr("Choose name, short name, crest and kit colours. You start with an 18-player squad.", "Scegli nome, sigla, stemma e colori della divisa. Parti con una rosa di 18 giocatori."),
                tr("2 · Build the squad", "2 · Costruisci la rosa") to tr("Buy new players in the Market; sell from the Team screen. Value depends on rating, age and potential.", "Al Mercato compri nuovi giocatori; dalla Squadra puoi vendere. Il valore dipende da valutazione, età e potenziale."),
                tr("3 · Set your strategy", "3 · Definisci la strategia") to tr("In Tactics choose the formation (4-3-3, 4-4-2, 3-5-2, 4-2-3-1), mentality and who plays in each position. A player out of position performs worse.", "In Tattiche scegli modulo (4-3-3, 4-4-2, 3-5-2, 4-2-3-1), mentalità e chi gioca in ogni posizione. Un giocatore fuori ruolo rende meno."),
                tr("4 · Play the matches", "4 · Gioca le partite") to tr("Next Match simulates the game minute by minute with goals, saves, possession, shots and xG. Starters get tired: rotate your squad!", "Partita Successiva simula l'incontro minuto per minuto con gol, parate, possesso, tiri e xG. I titolari si stancano: fai turnover!"),
                tr("5 · Climb the tables", "5 · Scala le classifiche") to tr("10-team home-and-away league, knockout Cup, Rivals challenges and weekly events.", "Campionato a 10 squadre con andata e ritorno, Coppa a eliminazione diretta, sfide Rivals ed eventi settimanali."),
                tr("Training", "Allenamento") to tr("3 sessions a day: a player far from his potential improves more easily.", "3 sessioni al giorno: un giocatore lontano dal suo potenziale migliora più facilmente."),
                tr("Missions", "Missioni") to tr("New missions every day with coin and gem rewards. The + next to the gems gives a daily bonus.", "Ogni giorno nuove missioni con premi in monete e gemme. Il + accanto alle gemme dà un bonus giornaliero."),
                tr("End of season", "Fine stagione") to tr("Prizes based on final position. Then young players grow, veterans decline and it starts again.", "Premi in base alla posizione. Poi i giovani crescono, i veterani calano e si riparte."),
                "Offline" to tr("Everything is played on your phone, offline. Rivals and events are simulated opponents; teams and players are fictional.", "Tutto si gioca sul tuo telefono, senza connessione. Rivals ed eventi sono avversari simulati; squadre e giocatori sono di fantasia."),
            ).forEach { (t, d) ->
                Panel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(t, color = Pal.gold, fontWeight = FontWeight.Black)
                    Text(d, color = Color.White, fontSize = 13.sp)
                }
            }
        }
        Footer()
    }
}

// ---------------- Creazione squadra ----------------

@Composable
fun CreateScreen(ctl: Controller) {
    var name by remember { mutableStateOf("DiCu FC") }
    var short by remember { mutableStateOf("DCU") }
    var shortEdited by remember { mutableStateOf(false) }
    var primary by remember { mutableLongStateOf(0xFF1E5BD8) }
    var secondary by remember { mutableLongStateOf(0xFFFFFFFF) }
    var badge by remember { mutableIntStateOf(1) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            LanguageSwitch(accent = Pal.gold, onAccent = Color.Black, background = Pal.panel)
        }
        Image(painterResource(R.drawable.img_title), "Soccer Manager Rivals", Modifier.fillMaxWidth(0.85f).aspectRatio(270f / 126f))
        Text(tr("Manage your team, dominate the league and challenge managers from around the world!", "Gestisci la tua squadra, domina il campionato e sfida manager da tutto il mondo!"), color = Pal.sub, fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Badge(primary, secondary, badge, short, 96.dp, crown = true)
            Jersey(primary, secondary, 10, 84.dp)
        }
        Spacer(Modifier.height(10.dp))
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Pal.gold, unfocusedBorderColor = Pal.line,
            focusedLabelColor = Pal.gold, unfocusedLabelColor = Pal.sub, cursorColor = Pal.gold,
        )
        OutlinedTextField(
            name, { v ->
                name = v.take(22)
                if (!shortEdited) short = autoShort(name)
            }, label = { Text(tr("Team name", "Nome della squadra")) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        )
        OutlinedTextField(
            short, { v -> short = v.uppercase().filter { it.isLetterOrDigit() }.take(3); shortEdited = true },
            label = { Text(tr("Short name (3 letters)", "Sigla (3 lettere)")) }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        )
        SectionTitle(tr("Crest", "Stemma"))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (b in 0 until 6) Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(if (badge == b) Pal.panelHi else Pal.panel)
                    .border(2.dp, if (badge == b) Pal.gold else Color.Transparent, RoundedCornerShape(10.dp)).clickable { badge = b },
                contentAlignment = Alignment.Center,
            ) { Badge(primary, secondary, b, "", 38.dp) }
        }
        SectionTitle(tr("Main kit colour", "Colore principale della divisa"))
        ColorRow(primary) { primary = it }
        SectionTitle(tr("Secondary colour", "Colore secondario"))
        ColorRow(secondary) { secondary = it }
        Spacer(Modifier.height(18.dp))
        BigButton(tr("Create the team and start", "Crea la squadra e inizia"), Modifier.fillMaxWidth(), enabled = name.isNotBlank() && short.length >= 2) {
            ctl.create(name.trim(), short, primary, secondary, badge)
        }
        Footer()
    }
}

private fun autoShort(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() && it.uppercase() != "FC" }
    val s = if (words.size >= 2) words.take(3).joinToString("") { it.take(1) } else words.firstOrNull().orEmpty()
    return (s + (words.firstOrNull() ?: "")).uppercase().filter { it.isLetterOrDigit() }.take(3).ifEmpty { "FC" }
}

@Composable
private fun ColorRow(selected: Long, onPick: (Long) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Names.kitColors.forEach { col ->
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(Color(col))
                    .border(if (selected == col) 3.dp else 1.dp, if (selected == col) Pal.gold else Color(0x55FFFFFF), CircleShape)
                    .clickable { onPick(col) },
            )
        }
    }
}
