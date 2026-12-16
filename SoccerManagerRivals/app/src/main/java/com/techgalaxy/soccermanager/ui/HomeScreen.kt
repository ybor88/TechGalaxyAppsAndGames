// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.ui

import com.techgalaxy.soccermanager.i18n.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techgalaxy.soccermanager.data.Career
import com.techgalaxy.soccermanager.data.Role
import com.techgalaxy.soccermanager.game.Game
import com.techgalaxy.soccermanager.game.NextMatch
import com.techgalaxy.soccermanager.game.formatCoins

@Composable
fun TopHeader(c: Career, ctl: Controller) {
    var bonus by remember { mutableStateOf<String?>(null) }
    val club = c.userClub
    Row(
        Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF0B1A3F), Color(0xFF0A1633))))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("≡", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(CircleShape).clickable { ctl.page = Page.MAIN; ctl.tab = Tab.MORE }.padding(horizontal = 6.dp))
        Badge(club.primary, club.secondary, club.badge, club.short, 42.dp, crown = true)
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(club.name, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Lv. ${c.level}", "Liv. ${c.level}"), color = Pal.gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(Modifier.width(5.dp))
                Bar(c.levelProgress, Pal.gold, Modifier.width(52.dp), 5.dp)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0x55000000)).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🪙", fontSize = 12.sp); Spacer(Modifier.width(4.dp))
                Text(formatCoins(c.coins), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Spacer(Modifier.height(3.dp))
            Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0x55000000)).padding(start = 8.dp, end = 3.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("💎", fontSize = 12.sp); Spacer(Modifier.width(4.dp))
                Text("${c.gems}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.width(4.dp))
                Box(Modifier.size(18.dp).clip(CircleShape).background(Pal.green).clickable {
                    val got = ctl.act { Game.claimGemBonus(it, ctl.today()) } == true
                    bonus = if (got) tr("Daily bonus claimed: +20 gems 💎", "Bonus giornaliero riscattato: +20 gemme 💎") else tr("You've already claimed today's bonus. Come back tomorrow!", "Hai già riscattato il bonus di oggi. Torna domani!")
                }, contentAlignment = Alignment.Center) { Text("+", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp) }
            }
        }
    }
    bonus?.let { InfoDialog(tr("Gems", "Gemme"), it) { bonus = null } }
}

@Composable
fun InfoDialog(title: String, text: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Pal.panel,
        title = { Text(title, color = Color.White, fontWeight = FontWeight.Black) },
        text = { Text(text, color = Pal.sub) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK", color = Pal.gold, fontWeight = FontWeight.Bold) } },
    )
}

/** Campo da gioco con le maglie dei titolari nelle posizioni del modulo. */
@Composable
fun Pitch(c: Career, modifier: Modifier = Modifier, highlight: Int = -1, onSlot: ((Int) -> Unit)? = null) {
    val club = c.userClub
    val lineup = Game.validLineup(c)
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(0.9f).clip(RoundedCornerShape(14.dp)).border(2.dp, Color(0x55FFFFFF), RoundedCornerShape(14.dp))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            for (i in 0 until 10) drawRect(if (i % 2 == 0) Color(0xFF2E8B3A) else Color(0xFF379944), Offset(0f, h * i / 10f), Size(w, h / 10f))
            val line = Color(0xCCFFFFFF); val st = Stroke(width = 2.5f)
            drawRect(line, Offset(w * 0.04f, h * 0.03f), Size(w * 0.92f, h * 0.94f), style = st)
            drawLine(line, Offset(w * 0.04f, h / 2), Offset(w * 0.96f, h / 2), 2.5f)
            drawCircle(line, w * 0.14f, Offset(w / 2, h / 2), style = st)
            drawRect(line, Offset(w * 0.25f, h * 0.03f), Size(w * 0.5f, h * 0.14f), style = st)
            drawRect(line, Offset(w * 0.25f, h * 0.83f), Size(w * 0.5f, h * 0.14f), style = st)
            drawRect(line, Offset(w * 0.38f, h * 0.03f), Size(w * 0.24f, h * 0.05f), style = st)
            drawRect(line, Offset(w * 0.38f, h * 0.92f), Size(w * 0.24f, h * 0.05f), style = st)
        }
        Text(c.formation.label, color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp,
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x88000000)).padding(horizontal = 8.dp, vertical = 3.dp))
        val bw = maxWidth; val bh = maxHeight
        val cell = 62.dp
        c.formation.slots.forEachIndexed { i, slot ->
            val p = c.player(lineup.getOrElse(i) { -1 })
            Column(
                Modifier.offset(bw * slot.x - cell / 2, bh * (0.03f + slot.y * 0.84f) - cell * 0.5f).width(cell)
                    .let { if (onSlot != null) it.clip(RoundedCornerShape(8.dp)).clickable { onSlot(i) } else it }
                    .let { if (i == highlight) it.background(Color(0x66FFC83D), RoundedCornerShape(8.dp)) else it },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (p == null) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0x66000000)), contentAlignment = Alignment.Center) { Text("?", color = Color.White) }
                } else {
                    Jersey(club.primary, club.secondary, p.number, 34.dp, goalkeeper = slot.role == Role.GK)
                    Text(p.name.substringAfter(' '), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    val off = p.role != slot.role
                    Text("★${p.rating}", color = if (off) Pal.red else Pal.gold, fontSize = 10.sp, fontWeight = FontWeight.Black,
                        modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Color(0x99000000)).padding(horizontal = 4.dp))
                }
            }
        }
    }
}

@Composable
fun HomeTab(c: Career, ctl: Controller) {
    var confirmSeason by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
        Spacer(Modifier.height(8.dp))
        Pitch(c, Modifier.clickable { ctl.tab = Tab.TACTICS })
        Spacer(Modifier.height(10.dp))
        val next = Game.nextMatch(c)
        val pos = Game.position(c)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (next != null) {
                val opp = c.club(Game.opponentOf(c, next))
                val home = when (next) { is NextMatch.League -> next.fixture.home == c.userClubId; is NextMatch.Cup -> next.tie.home == c.userClubId }
                Tile("⚽", tr("Next Match", "Partita Successiva"), "${if (home) "vs" else "@"} ${opp.short}", Modifier.weight(1f), Pal.green, badge = null) {
                    ctl.page = Page.MATCH; ctl.outcome = null
                }
            } else if (c.seasonOver) {
                Tile("🎉", tr("New Season", "Nuova Stagione"), tr("Season ${c.season + 1}", "Stagione ${c.season + 1}"), Modifier.weight(1f), Color(0xFFE0A800)) { confirmSeason = true }
            }
            Tile("🛒", tr("Market", "Mercato"), tr("${Game.market(c).size} players", "${Game.market(c).size} giocatori"), Modifier.weight(1f)) { ctl.page = Page.MARKET }
            Tile("🏋", tr("Training", "Allenamento"), tr("${c.trainingLeft} sessions", "${c.trainingLeft} sessioni"), Modifier.weight(1f)) { ctl.page = Page.TRAINING }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tile("🏆", tr("League", "Campionato"), tr("Position $pos", "$pos° posto"), Modifier.weight(1f)) { ctl.tab = Tab.TABLES }
            Tile("🥇", tr("Cup", "Coppa"), Game.cupLabel(c), Modifier.weight(1f)) { ctl.tab = Tab.TABLES }
            Tile("⭐", tr("Events", "Eventi"), if (Game.eventActive(c)) tr("Active", "Attivo") else tr("Completed", "Completato"), Modifier.weight(1f),
                badge = if (Game.eventActive(c)) "!" else null) { ctl.page = Page.EVENTS }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val missions = c.missions.count { it.done && !it.claimed }
            Tile("🎯", tr("Missions", "Missioni"), tr("${c.missions.count { it.claimed }}/${c.missions.size} completed", "${c.missions.count { it.claimed }}/${c.missions.size} completate"), Modifier.weight(1f),
                badge = if (missions > 0) "$missions" else null) { ctl.page = Page.MISSIONS }
            Tile("⚔", "Rivals", tr("${c.rivalsPoints} points", "${c.rivalsPoints} punti"), Modifier.weight(1f)) { ctl.page = Page.RIVALS }
        }
        if (c.news.isNotEmpty()) {
            SectionTitle(tr("Latest news", "Ultime notizie"))
            Panel(Modifier.fillMaxWidth()) {
                c.news.take(4).forEach { Text("• ${it.text}", color = Pal.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) }
            }
        }
        Footer()
    }
    if (confirmSeason) {
        val pos = Game.position(c)
        AlertDialog(
            onDismissRequest = { confirmSeason = false }, containerColor = Pal.panel,
            title = { Text(tr("Season ${c.season} over", "Stagione ${c.season} conclusa"), color = Color.White, fontWeight = FontWeight.Black) },
            text = {
                Text(tr("You finished in position $pos (${c.wins}W ${c.draws}D ${c.losses}L).\nCup: ${Game.cupLabel(c)}.\n\n", "Hai chiuso al $pos° posto (${c.wins}V ${c.draws}N ${c.losses}P).\nCoppa: ${Game.cupLabel(c)}.\n\n") +
                    tr("In the new season young players grow, veterans decline and the fixtures restart.", "Nella nuova stagione i giovani crescono, i veterani calano e riparte il calendario."), color = Pal.sub)
            },
            confirmButton = { TextButton(onClick = { confirmSeason = false; ctl.act { Game.newSeason(it) } }) { Text(tr("Start season ${c.season + 1}", "Inizia stagione ${c.season + 1}"), color = Pal.gold, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { confirmSeason = false }) { Text(tr("Later", "Più tardi"), color = Pal.sub) } },
        )
    }
}

@Composable
fun Tile(icon: String, title: String, sub: String, modifier: Modifier = Modifier, color: Color = Pal.panel, badge: String? = null, onClick: () -> Unit) {
    Box(modifier) {
        val shape = RoundedCornerShape(14.dp)
        Column(
            Modifier.fillMaxWidth().height(96.dp).clip(shape)
                .background(Brush.verticalGradient(listOf(color.copy(alpha = 1f), lerpDark(color))))
                .border(1.dp, Color(0x55FFFFFF), shape).clickable(onClick = onClick).padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Text(icon, fontSize = 26.sp)
            Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 14.sp)
            Text(sub, color = if (color == Pal.panel) Pal.gold else Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (badge != null) Box(
            Modifier.align(Alignment.TopEnd).offset(4.dp, (-4).dp).size(22.dp).clip(CircleShape).background(Pal.red),
            contentAlignment = Alignment.Center,
        ) { Text(badge, color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp) }
    }
}

private fun lerpDark(c: Color) = Color(c.red * 0.6f, c.green * 0.6f, c.blue * 0.6f, 1f)
