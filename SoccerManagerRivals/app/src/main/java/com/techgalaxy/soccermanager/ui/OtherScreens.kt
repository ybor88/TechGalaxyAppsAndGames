// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.ui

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
            listOf("Campionato", "Coppa", "Marcatori", "Statistiche").forEachIndexed { i, t ->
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
    Text("Stagione ${c.season} · Giornata ${(c.round - 1).coerceAtMost(c.totalRounds)}/${c.totalRounds}", color = Pal.sub, fontSize = 12.sp)
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
        Text("#", color = Pal.sub, fontSize = 12.sp, modifier = Modifier.width(22.dp))
        Text("Squadra", color = Pal.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
        listOf("G", "V", "N", "P", "DR", "PT").forEach { Text(it, color = Pal.sub, fontSize = 12.sp, modifier = Modifier.width(if (it == "DR" || it == "PT") 32.dp else 24.dp), textAlign = TextAlign.Center) }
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
    SectionTitle("Ultimi risultati")
    val last = c.fixtures.filter { it.played }.maxOfOrNull { it.round }
    if (last == null) Text("Il campionato non è ancora iniziato.", color = Pal.sub, fontSize = 13.sp)
    else c.fixtures.filter { it.round == last }.forEach { f ->
        Text("G$last · ${c.club(f.home).name} ${f.homeGoals}-${f.awayGoals} ${c.club(f.away).name}",
            color = if (f.home == c.userClubId || f.away == c.userClubId) Pal.gold else Pal.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 1.dp))
    }
}

@Composable
private fun CupView(c: Career) {
    Text("Coppa a eliminazione diretta tra 16 squadre, in gara secca (in caso di pareggio si va ai rigori).", color = Pal.sub, fontSize = 12.sp)
    for (stage in 0..3) {
        val ties = c.cup.filter { it.stage == stage }
        SectionTitle("${CUP_STAGES[stage]} · dopo la giornata ${CUP_AFTER_ROUND[stage]}")
        if (ties.isEmpty()) { Text("Da definire", color = Pal.sub, fontSize = 13.sp); continue }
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
    Text("* = deciso ai rigori", color = Pal.sub, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun Scorers(c: Career) {
    val list = Game.topScorers(c)
    if (list.isEmpty()) { Text("Ancora nessun gol in questa stagione.", color = Pal.sub); return }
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
        Text("Statistiche avanzate · ${c.userClub.name}", color = Color.White, fontWeight = FontWeight.Black)
        Text("Campionato e coppa, stagione ${c.season}", color = Pal.sub, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        StatRow("Partite giocate", "${c.matches}")
        StatRow("Vittorie / Pareggi / Sconfitte", "${c.wins} / ${c.draws} / ${c.losses}")
        StatRow("Percentuale vittorie", "${c.wins * 100 / m}%")
        StatRow("Gol fatti / subiti", "${c.goalsFor} / ${c.goalsAgainst}")
        StatRow("Media gol fatti", String.format(java.util.Locale.ITALY, "%.2f", c.goalsFor.toDouble() / m))
        StatRow("Media gol subiti", String.format(java.util.Locale.ITALY, "%.2f", c.goalsAgainst.toDouble() / m))
        StatRow("Tiri fatti / subiti", "${c.shotsFor} / ${c.shotsAgainst}")
        StatRow("Precisione realizzativa", if (c.shotsFor > 0) "${c.goalsFor * 100 / c.shotsFor}%" else "-")
        StatRow("Possesso medio", if (c.matches > 0) "${c.possessionSum / m}%" else "-")
        StatRow("Porta inviolata", "${c.cleanSheets}")
        StatRow("Forza squadra", "★${Game.overall(c, c.userClubId)}")
    }
    SectionTitle("Migliori della rosa")
    val squad = c.squad()
    squad.maxByOrNull { it.goals }?.takeIf { it.goals > 0 }?.let { StatRow("Capocannoniere", "${it.name} (${it.goals})") }
    squad.maxByOrNull { it.assists }?.takeIf { it.assists > 0 }?.let { StatRow("Assist-man", "${it.name} (${it.assists})") }
    squad.maxByOrNull { it.rating }?.let { StatRow("Giocatore più forte", "${it.name} ★${it.rating}") }
    squad.filter { it.age <= 21 }.maxByOrNull { it.potential }?.let { StatRow("Miglior talento", "${it.name} (pot. ${it.potential})") }
    if (c.trophies.isNotEmpty()) {
        SectionTitle("Bacheca")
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
        MenuEntry("🎯", "Missioni giornaliere", "${c.missions.count { it.done && !it.claimed }} premi da riscattare") { ctl.page = Page.MISSIONS }
        MenuEntry("⚔", "Sfide Rivals", "Sfida altri manager · ${c.rivalsLeft}/$RIVALS_PER_DAY oggi") { ctl.page = Page.RIVALS }
        MenuEntry("⭐", "Eventi speciali", "${Game.eventName(c)} · ${if (Game.eventActive(c)) "Turno ${c.eventStage + 1}/3" else "Completato"}") { ctl.page = Page.EVENTS }
        MenuEntry("🛒", "Mercato", "Compra nuovi giocatori") { ctl.page = Page.MARKET }
        MenuEntry("🏋", "Allenamento", "Fai crescere la tua rosa") { ctl.page = Page.TRAINING }
        MenuEntry("❓", "Come si gioca", "Guida rapida") { ctl.page = Page.HOWTO }
        SectionTitle("Bacheca trofei")
        Panel(Modifier.fillMaxWidth()) {
            if (c.trophies.isEmpty()) Text("Nessun trofeo... ancora! Vinci campionato o coppa.", color = Pal.sub, fontSize = 13.sp)
            c.trophies.forEach { Text("🏆 $it", color = Pal.gold, fontWeight = FontWeight.Bold) }
            Text("Vittorie Rivals: ${c.rivalsWins}", color = Pal.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        }
        SectionTitle("Notizie")
        Panel(Modifier.fillMaxWidth()) {
            c.news.take(12).forEach { Text("• ${it.text}", color = Pal.sub, fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp)) }
        }
        Spacer(Modifier.height(12.dp))
        BigButton("Nuova carriera", Modifier.fillMaxWidth(), color = Color(0xFF8E2424)) { confirmReset = true }
        Footer()
    }
    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false }, containerColor = Pal.panel,
        title = { Text("Ricominciare?", color = Color.White, fontWeight = FontWeight.Black) },
        text = { Text("Cancelli la carriera di ${c.userClub.name} e crei una nuova squadra. L'operazione non si può annullare.", color = Pal.sub) },
        confirmButton = { TextButton(onClick = { confirmReset = false; ctl.reset() }) { Text("Sì, ricomincia", color = Pal.red, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Annulla", color = Pal.sub) } },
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
        SubHeader("Missioni giornaliere", onBack = { ctl.page = Page.MAIN })
        Column(Modifier.padding(horizontal = 12.dp)) {
            Text("Nuove missioni ogni giorno. Completale e riscatta monete, gemme e XP.", color = Pal.sub, fontSize = 12.sp)
            c.missions.forEachIndexed { i, m ->
                Panel(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.text, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Premio: ${com.techgalaxy.soccermanager.game.formatCoins(m.coins)} 🪙 + ${m.gems} 💎 + 50 XP", color = Pal.sub, fontSize = 12.sp)
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Bar(m.progress / m.target.toFloat(), Pal.green, Modifier.weight(1f), 6.dp)
                                Text("  ${m.progress}/${m.target}", color = Color.White, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        when {
                            m.claimed -> Pill("✓ Fatto", Color(0xFF555F7A))
                            m.done -> Pill("Riscatta", Pal.green) { ctl.message(ctl.act { Game.claim(it, i) } ?: "Premio riscattato!") }
                            else -> Pill("In corso", Pal.panelHi)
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
                Text("I tuoi punti Rivals: ${c.rivalsPoints}", color = Pal.gold, fontWeight = FontWeight.Black, fontSize = 18.sp)
                Text("Sfida le squadre degli altri manager: vittoria +25 punti, pareggio +5, sconfitta -15. Hai $RIVALS_PER_DAY sfide al giorno.",
                    color = Pal.sub, fontSize = 12.sp)
            }
            SectionTitle("Sfidanti")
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
                    Pill("Sfida", if (c.rivalsLeft > 0) Pal.red else Color(0xFF555F7A)) {
                        if (c.rivalsLeft > 0) ctl.showMatch(ctl.act { Game.playRival(it, r.id) })
                        else ctl.message("Sfide finite per oggi: torna domani!")
                    }
                }
            }
            SectionTitle("Classifica Rivals")
            Game.rivalsRanking(c).forEachIndexed { i, (name, pts) ->
                val me = name.startsWith("Tu ·")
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
        SubHeader("Eventi speciali", onBack = { ctl.page = Page.MAIN })
        Column(Modifier.padding(horizontal = 12.dp)) {
            Panel(Modifier.fillMaxWidth(), color = Color(0xFF3A1D6E)) {
                Text("⭐ ${Game.eventName(c)}", color = Pal.gold, fontWeight = FontWeight.Black, fontSize = 20.sp)
                Text("Evento della settimana: supera 3 turni contro le All Stars e vinci gemme. Si rinnova ogni lunedì.", color = Pal.sub, fontSize = 13.sp)
            }
            for (i in EVENT_STRENGTH.indices) {
                val done = c.eventStage > i
                val current = c.eventStage == i
                Panel(Modifier.fillMaxWidth().padding(vertical = 4.dp), color = if (current) Pal.panelHi else Pal.panel) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (done) "✅" else if (current) "▶" else "🔒", fontSize = 22.sp, color = Pal.green, modifier = Modifier.width(36.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Turno ${i + 1} · ${listOf("All Stars Bronzo", "All Stars Argento", "All Stars Oro")[i]}", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Forza ★${EVENT_STRENGTH[i].toInt()} · Premio ${EVENT_GEMS[i]} 💎", color = Pal.sub, fontSize = 12.sp)
                        }
                        if (current) Pill("Gioca", Pal.green) { ctl.showMatch(ctl.act { Game.playEvent(it) }) }
                    }
                }
            }
            if (!Game.eventActive(c)) Text("Evento completato! 🎉 Torna la prossima settimana per un nuovo evento.", color = Pal.green, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp))
        }
        Footer()
    }
}

@Composable
fun HowToPage(ctl: Controller) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SubHeader("Come si gioca", onBack = { ctl.page = Page.MAIN })
        Column(Modifier.padding(horizontal = 12.dp)) {
            listOf(
                "1 · Crea la tua squadra" to "Scegli nome, sigla, stemma e colori della divisa. Parti con una rosa di 18 giocatori.",
                "2 · Costruisci la rosa" to "Al Mercato compri nuovi giocatori; dalla Squadra puoi vendere. Il valore dipende da valutazione, età e potenziale.",
                "3 · Definisci la strategia" to "In Tattiche scegli modulo (4-3-3, 4-4-2, 3-5-2, 4-2-3-1), mentalità e chi gioca in ogni posizione. Un giocatore fuori ruolo rende meno.",
                "4 · Gioca le partite" to "Partita Successiva simula l'incontro minuto per minuto con gol, parate, possesso, tiri e xG. I titolari si stancano: fai turnover!",
                "5 · Scala le classifiche" to "Campionato a 10 squadre con andata e ritorno, Coppa a eliminazione diretta, sfide Rivals ed eventi settimanali.",
                "Allenamento" to "3 sessioni al giorno: un giocatore lontano dal suo potenziale migliora più facilmente.",
                "Missioni" to "Ogni giorno nuove missioni con premi in monete e gemme. Il + accanto alle gemme dà un bonus giornaliero.",
                "Fine stagione" to "Premi in base alla posizione. Poi i giovani crescono, i veterani calano e si riparte.",
                "Offline" to "Tutto si gioca sul tuo telefono, senza connessione. Rivals ed eventi sono avversari simulati; squadre e giocatori sono di fantasia.",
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
        Image(painterResource(R.drawable.img_title), "Soccer Manager Rivals", Modifier.fillMaxWidth(0.85f).aspectRatio(270f / 126f))
        Text("Gestisci la tua squadra, domina il campionato e sfida manager da tutto il mondo!", color = Pal.sub, fontSize = 13.sp, textAlign = TextAlign.Center)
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
            }, label = { Text("Nome della squadra") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        )
        OutlinedTextField(
            short, { v -> short = v.uppercase().filter { it.isLetterOrDigit() }.take(3); shortEdited = true },
            label = { Text("Sigla (3 lettere)") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        )
        SectionTitle("Stemma")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (b in 0 until 6) Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(if (badge == b) Pal.panelHi else Pal.panel)
                    .border(2.dp, if (badge == b) Pal.gold else Color.Transparent, RoundedCornerShape(10.dp)).clickable { badge = b },
                contentAlignment = Alignment.Center,
            ) { Badge(primary, secondary, b, "", 38.dp) }
        }
        SectionTitle("Colore principale della divisa")
        ColorRow(primary) { primary = it }
        SectionTitle("Colore secondario")
        ColorRow(secondary) { secondary = it }
        Spacer(Modifier.height(18.dp))
        BigButton("Crea la squadra e inizia", Modifier.fillMaxWidth(), enabled = name.isNotBlank() && short.length >= 2) {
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
