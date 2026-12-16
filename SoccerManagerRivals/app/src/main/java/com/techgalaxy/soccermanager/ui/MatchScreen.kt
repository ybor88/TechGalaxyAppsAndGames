// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.ui

import com.techgalaxy.soccermanager.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techgalaxy.soccermanager.data.Career
import com.techgalaxy.soccermanager.data.Mentality
import com.techgalaxy.soccermanager.game.EventType
import com.techgalaxy.soccermanager.game.Game
import com.techgalaxy.soccermanager.game.NextMatch
import com.techgalaxy.soccermanager.game.Outcome
import com.techgalaxy.soccermanager.game.Side
import com.techgalaxy.soccermanager.game.formatCoins
import kotlinx.coroutines.delay

@Composable
fun MatchPage(c: Career, ctl: Controller) {
    val o = ctl.outcome
    if (o == null) PreMatch(c, ctl) else LiveMatch(o, ctl)
}

@Composable
private fun PreMatch(c: Career, ctl: Controller) {
    val next = Game.nextMatch(c)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SubHeader(tr("Next Match", "Partita Successiva"), onBack = { ctl.page = Page.MAIN })
        if (next == null) {
            Text(tr("No matches scheduled: the season is over.", "Nessuna partita in programma: la stagione è finita."), color = Pal.sub, modifier = Modifier.padding(16.dp)); return@Column
        }
        val oppId = Game.opponentOf(c, next)
        val (home, comp) = when (next) {
            is NextMatch.League -> (next.fixture.home == c.userClubId) to tr("League · Matchday ${next.fixture.round}/${c.totalRounds}", "Campionato · Giornata ${next.fixture.round}/${c.totalRounds}")
            is NextMatch.Cup -> (next.tie.home == c.userClubId) to tr("Cup · ${com.techgalaxy.soccermanager.game.CUP_STAGES[next.tie.stage]}", "Coppa · ${com.techgalaxy.soccermanager.game.CUP_STAGES[next.tie.stage]}")
        }
        val me = Game.side(c, c.userClubId); val opp = Game.side(c, oppId)
        Column(Modifier.padding(horizontal = 14.dp)) {
            Panel(Modifier.fillMaxWidth()) {
                Text(comp, color = Pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val (l, r) = if (home) me to opp else opp to me
                    TeamBlock(l, Modifier.weight(1f))
                    Text("VS", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    TeamBlock(r, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Text(if (home) tr("Home match: small advantage", "Giochi in casa: piccolo vantaggio") else tr("Away match", "Giochi in trasferta"), color = Pal.sub, fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            SectionTitle(tr("Comparison", "Confronto"))
            Panel(Modifier.fillMaxWidth()) {
                Compare(tr("Attack", "Attacco"), me.attack, opp.attack)
                Compare(tr("Defence", "Difesa"), me.defense, opp.defense)
            }
            SectionTitle(tr("Mentality", "Mentalità"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Mentality.entries.forEach { m ->
                    Pill(m.label, if (c.mentality == m) Pal.gold else Pal.panelHi, if (c.mentality == m) Color.Black else Color.White, Modifier.weight(1f)) {
                        ctl.act { it.mentality = m }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(tr("Formation ${c.formation.label} · change line-up and formation in Tactics", "Modulo ${c.formation.label} · cambia formazione e modulo in Tattiche"), color = Pal.sub, fontSize = 12.sp)
            val tired = c.squad().filter { it.id in c.lineup && it.fitness < 60 }
            if (tired.isNotEmpty()) Text(tr("⚠ Tired starters: ${tired.joinToString { it.name.substringAfter(' ') }}", "⚠ Titolari stanchi: ${tired.joinToString { it.name.substringAfter(' ') }}"), color = Color(0xFFFFB74D), fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(16.dp))
            BigButton(tr("⚽  Play the match", "⚽  Gioca la partita"), Modifier.fillMaxWidth()) {
                ctl.outcome = ctl.act { Game.playNext(it) }
            }
            Spacer(Modifier.height(8.dp))
            BigButton(tr("Edit tactics", "Modifica tattica"), Modifier.fillMaxWidth(), color = Pal.panelHi) { ctl.page = Page.MAIN; ctl.tab = Tab.TACTICS }
        }
        Footer()
    }
}

@Composable
private fun TeamBlock(s: Side, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Badge(s.primary, s.secondary, s.badge, s.short, 64.dp)
        Text(s.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 2)
        Text("★${((s.attack + s.defense) / 2).toInt()}", color = Pal.gold, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun Compare(label: String, a: Double, b: Double) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("${a.toInt()}", color = if (a >= b) Pal.green else Color.White, fontWeight = FontWeight.Black, modifier = Modifier.width(34.dp))
        Box(Modifier.weight(1f)) {
            Bar((a / (a + b)).toFloat(), Pal.green, Modifier.fillMaxWidth(), 8.dp)
        }
        Text("${b.toInt()}", color = if (b > a) Pal.red else Color.White, fontWeight = FontWeight.Black, modifier = Modifier.width(34.dp), textAlign = TextAlign.End)
    }
    Text(label, color = Pal.sub, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
}

@Composable
private fun LiveMatch(o: Outcome, ctl: Controller) {
    val r = o.report
    var minute by remember(o) { mutableIntStateOf(0) }
    var fast by remember(o) { mutableStateOf(false) }
    LaunchedEffect(o) {
        while (minute < 90) {
            delay(if (fast) 8 else 95)
            minute++
        }
    }
    val shown = r.events.filter { it.minute <= minute }
    val gh = shown.count { it.type == EventType.GOAL && it.home }
    val ga = shown.count { it.type == EventType.GOAL && !it.home }
    val finished = minute >= 90
    val listState = rememberLazyListState()
    LaunchedEffect(shown.size) { if (shown.isNotEmpty()) listState.animateScrollToItem(0) }
    Column(Modifier.fillMaxSize()) {
        SubHeader(o.competition, onBack = { ctl.page = Page.MAIN; ctl.outcome = null })
        Panel(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Badge(r.home.primary, r.home.secondary, r.home.badge, r.home.short, 52.dp)
                    Text(r.home.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$gh - $ga", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black)
                    if (finished && r.pensHome >= 0) Text(tr("penalties ${r.pensHome}-${r.pensAway}", "rigori ${r.pensHome}-${r.pensAway}"), color = Pal.gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(if (finished) tr("FULL TIME", "FINALE") else "$minute'", color = if (finished) Pal.gold else Pal.green, fontWeight = FontWeight.Black)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Badge(r.away.primary, r.away.secondary, r.away.badge, r.away.short, 52.dp)
                    Text(r.away.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(6.dp))
            Bar(minute / 90f, Pal.green, Modifier.fillMaxWidth(), 4.dp)
        }
        // Statistiche che crescono durante la partita.
        val f = minute / 90f
        val shotsH = shown.count { it.home && it.type != EventType.YELLOW }
        val shotsA = shown.count { !it.home && it.type != EventType.YELLOW }
        val onH = shown.count { it.home && (it.type == EventType.GOAL || it.type == EventType.SAVE) }
        val onA = shown.count { !it.home && (it.type == EventType.GOAL || it.type == EventType.SAVE) }
        val cardsH = shown.count { it.home && it.type == EventType.YELLOW }
        val cardsA = shown.count { !it.home && it.type == EventType.YELLOW }
        Panel(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            StatLine(tr("Possession", "Possesso palla"), "${r.possessionHome}%", "${100 - r.possessionHome}%", r.possessionHome / 100f)
            StatLine(tr("Shots", "Tiri"), "$shotsH", "$shotsA", ratio(shotsH, shotsA))
            StatLine(tr("Shots on target", "Tiri in porta"), "$onH", "$onA", ratio(onH, onA))
            StatLine(tr("Expected goals (xG)", "Gol attesi (xG)"), fmt(r.xgHome * f), fmt(r.xgAway * f), ratio2(r.xgHome, r.xgAway))
            StatLine(tr("Yellow cards", "Ammonizioni"), "$cardsH", "$cardsA", ratio(cardsH, cardsA))
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), state = listState) {
            items(shown.reversed()) { e ->
                val name = if (e.home) r.home.short else r.away.short
                val (icon, text) = when (e.type) {
                    EventType.GOAL -> "⚽" to tr("GOAL! ${e.player}", "GOL! ${e.player}") + (if (e.assist.isNotEmpty()) tr(" (assist ${e.assist})", " (assist ${e.assist})") else "")
                    EventType.SAVE -> "🧤" to tr("Save from ${e.player}'s shot", "Parata su tiro di ${e.player}")
                    EventType.MISS -> "💨" to tr("${e.player} shoots wide", "${e.player} tira fuori")
                    EventType.YELLOW -> "🟨" to tr("Booked: ${e.player}", "Ammonito ${e.player}")
                }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (e.type == EventType.GOAL) Color(0x552ECC40) else Color(0x22FFFFFF)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${e.minute}'", color = Pal.gold, fontWeight = FontWeight.Black, modifier = Modifier.width(34.dp))
                    Text(icon, modifier = Modifier.width(26.dp))
                    Text("$name · $text", color = Color.White, fontSize = 13.sp, fontWeight = if (e.type == EventType.GOAL) FontWeight.Black else FontWeight.Normal)
                }
            }
        }
        Column(Modifier.padding(12.dp)) {
            if (!finished) {
                BigButton(tr("Skip to the end ▶▶", "Salta alla fine ▶▶"), Modifier.fillMaxWidth(), color = Pal.panelHi) { fast = true }
            } else {
                val title = when { o.won -> tr("VICTORY!", "VITTORIA!"); o.lost -> tr("Defeat", "Sconfitta"); else -> tr("Draw", "Pareggio") }
                Text(title, color = when { o.won -> Pal.green; o.lost -> Pal.red; else -> Pal.gold }, fontSize = 22.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                val rewards = buildList {
                    if (o.coins > 0) add("+${formatCoins(o.coins)} 🪙")
                    if (o.gems > 0) add("+${o.gems} 💎")
                    add("+${o.xp} XP")
                }.joinToString("   ")
                Text(rewards, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                if (o.note.isNotEmpty()) Text(o.note, color = Pal.sub, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                BigButton(tr("Continue", "Continua"), Modifier.fillMaxWidth()) {
                    val back = when {
                        o.competition.startsWith("Rivals") -> Page.RIVALS
                        (o.competition.contains("Turno ") || o.competition.contains("Round ")) &&
                            !o.competition.startsWith("Coppa") && !o.competition.startsWith("Cup") -> Page.EVENTS
                        else -> Page.MAIN
                    }
                    ctl.outcome = null; ctl.page = back
                }
            }
        }
    }
}

private fun ratio(a: Int, b: Int) = if (a + b == 0) 0.5f else a.toFloat() / (a + b)
private fun ratio2(a: Double, b: Double) = if (a + b == 0.0) 0.5f else (a / (a + b)).toFloat()
private fun fmt(d: Double) = String.format(java.util.Locale.ITALY, "%.1f", d)

@Composable
private fun StatLine(label: String, a: String, b: String, frac: Float) {
    Column(Modifier.padding(vertical = 2.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(a, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(44.dp))
            Text(label, color = Pal.sub, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text(b, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(44.dp), textAlign = TextAlign.End)
        }
        Row(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50))) {
            Box(Modifier.weight(frac.coerceIn(0.01f, 0.99f)).fillMaxSize().background(Pal.green))
            Box(Modifier.weight((1 - frac).coerceIn(0.01f, 0.99f)).fillMaxSize().background(Color(0xFF5C6BC0)))
        }
    }
}
