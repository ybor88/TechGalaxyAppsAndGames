// LifeHub AI — Home: saluto, assistente, impegni di oggi, moduli e suggerimento del giorno. © Roberto Di Flumeri
package com.lifehub.ai.ui.schermate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifehub.ai.dominio.*
import com.lifehub.ai.ui.AppViewModel
import com.lifehub.ai.ui.C
import com.lifehub.ai.ui.Schermata
import com.lifehub.ai.ui.componenti.*
import java.time.LocalTime
import com.lifehub.ai.i18n.tr

@Composable
fun HomeSchermata(vm: AppViewModel, vai: (Schermata) -> Unit) {
    val s by vm.istantanea.collectAsState()
    val oggi = s.oggi
    val delGiorno = Ricorrenze.delGiorno(s.impegni, oggi)
    val daFare = Report.daFare(s.attivita, oggi).count { it.scadenza != null && it.scadenza <= oggi.plusDays(7).toEpochDay() }
    val documentiUrgenti = Scadenze.daGestire(s.documenti, oggi).size
    val suggerimento = remember(s) { Suggerimenti.delGiorno(s) }
    var nuovo by remember { mutableStateOf<Impegno?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Hi ${s.nome.ifBlank { "" }}! 👋", "Ciao ${s.nome.ifBlank { "" }}! 👋").replace(" !", "!"), style = MaterialTheme.typography.headlineMedium)
                Text(tr("Here's your summary for today", "Ecco il tuo riepilogo di oggi"), color = C.Tenue, fontSize = 15.sp)
            }
            Box(Modifier.size(46.dp).clip(CircleShape).background(C.Gradiente).clickable { vai(Schermata.PROFILO) }, contentAlignment = Alignment.Center) {
                Text(s.nome.take(1).uppercase().ifBlank { "?" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            }
        }
        Spacer(Modifier.height(18.dp))

        // Assistente IA
        Scheda(brush = C.GradienteCard, bordo = C.Bordo2, onClick = { vai(Schermata.ASSISTENTE) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(C.Gradiente), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("AI Assistant", "Assistente IA"), style = MaterialTheme.typography.titleMedium)
                    Text(tr("How can I help you today?", "Come posso aiutarti oggi?"), color = C.Tenue, fontSize = 14.sp)
                }
                Icon(Icons.Filled.ChevronRight, null, tint = C.Ciano)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x33000000)).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("E.g. \"Meeting tomorrow at 10\"", "Es. \"Riunione domani alle 10\""), color = C.Tenue, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.Send, null, tint = C.Ciano, modifier = Modifier.size(18.dp))
            }
        }

        // Oggi
        Sezione(tr("Today – ${Formati.dataBreve(oggi)}", "Oggi – ${Formati.dataBreve(oggi)}"), Icons.Filled.Today, tr("Agenda", "Agenda")) { vai(Schermata.AGENDA) }
        Scheda(padding = 6) {
            if (delGiorno.isEmpty()) {
                Text(tr("No events today. Enjoy your day!", "Nessun impegno oggi. Goditi la giornata!"), color = C.Tenue, modifier = Modifier.padding(12.dp))
            }
            delGiorno.forEach { i ->
                val fatto = i.completatoIl(oggi.toEpochDay())
                RigaImpegno(i, fatto, onSpunta = { vm.segna(i, oggi, !fatto) })
            }
            TextButton({ nuovo = Impegno(titolo = "", giorno = oggi.toEpochDay(), minuti = ((LocalTime.now().hour + 1) % 24) * 60) }, Modifier.padding(start = 4.dp)) {
                Icon(Icons.Filled.Add, null, tint = C.Ciano, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr("Add event", "Aggiungi impegno"), color = C.Ciano)
            }
        }

        // Moduli
        Sezione(tr("Your spaces", "I tuoi spazi"), Icons.Filled.GridView)
        val moduli = listOf(
            Modulo6(tr("Tasks", "Attività"), Icons.Filled.TaskAlt, C.Blu, daFare, Schermata.ATTIVITA),
            Modulo6(tr("Calendar", "Calendario"), Icons.Filled.CalendarMonth, C.Viola, 0, Schermata.AGENDA),
            Modulo6(tr("Finances", "Finanze"), Icons.Filled.AccountBalanceWallet, C.Verde, 0, Schermata.FINANZE),
            Modulo6(tr("Documents", "Documenti"), Icons.Filled.Description, C.Arancio, documentiUrgenti, Schermata.DOCUMENTI),
            Modulo6(tr("Health", "Salute"), Icons.Filled.Favorite, C.Rosa, 0, Schermata.SALUTE),
            Modulo6(tr("Goals", "Obiettivi"), Icons.Filled.Flag, C.Teal, 0, Schermata.OBIETTIVI),
        )
        moduli.chunked(3).forEach { riga ->
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                riga.forEach { m -> TesseraModulo(m, Modifier.weight(1f)) { vai(m.dest) } }
            }
        }

        // Suggerimento IA
        Sezione(tr("AI tip of the day", "Suggerimento IA del giorno"), Icons.Filled.Lightbulb)
        val col = C.suggerimento(suggerimento.area)
        Scheda(bordo = col.copy(alpha = .5f)) {
            Row(verticalAlignment = Alignment.Top) {
                IconaTonda(Icons.Filled.Lightbulb, C.Oro)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(suggerimento.titolo, fontWeight = FontWeight.Bold, color = col)
                    Spacer(Modifier.height(3.dp))
                    Text(suggerimento.testo, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("© Roberto Di Flumeri", fontSize = 11.sp, color = C.Tenue.copy(alpha = .6f), modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(16.dp))
    }

    nuovo?.let { i -> ModuloImpegno(i, onSalva = { vm.salva(it); nuovo = null }, onChiudi = { nuovo = null }) }
}

private data class Modulo6(val titolo: String, val icona: ImageVector, val colore: Color, val badge: Int, val dest: Schermata)

@Composable
private fun TesseraModulo(m: Modulo6, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Card).border(1.dp, C.Bordo, RoundedCornerShape(18.dp))
                .clickable(onClick = onClick).padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconaTonda(m.icona, m.colore, 46)
            Spacer(Modifier.height(8.dp))
            Text(m.titolo, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        if (m.badge > 0) {
            Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp).clip(CircleShape).background(C.Rosa), contentAlignment = Alignment.Center) {
                Text(m.badge.coerceAtMost(99).toString(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Riga di un impegno con barra colorata a sinistra, ora e spunta. */
@Composable
fun RigaImpegno(i: Impegno, fatto: Boolean, onSpunta: () -> Unit, onClick: (() -> Unit)? = null) {
    val col = C.categoria(i.categoria)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 8.dp).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().clip(CircleShape).background(col))
        Spacer(Modifier.width(12.dp))
        Text(if (i.minuti == null) tr("All\nday", "Tutto\nil giorno") else Formati.ora(i.minuti), fontWeight = FontWeight.Bold, fontSize = if (i.minuti == null) 11.sp else 15.sp,
            color = if (fatto) C.Tenue else C.Testo, modifier = Modifier.width(58.dp), lineHeight = 13.sp)
        Column(Modifier.weight(1f)) {
            Text(i.titolo, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (fatto) C.Tenue else C.Testo, textDecoration = if (fatto) TextDecoration.LineThrough else null)
            val sotto = listOfNotNull(i.luogo, i.categoria.etichetta, if (i.ricorrenza != Ricorrenza.NESSUNA) i.ricorrenza.etichetta else null).joinToString(" · ")
            Text(sotto, fontSize = 12.sp, color = C.Tenue, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SpuntaTonda(fatto, onClick = onSpunta)
    }
}
