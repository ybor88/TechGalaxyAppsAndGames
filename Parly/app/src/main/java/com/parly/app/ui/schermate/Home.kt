// Parly — Home: obiettivo del giorno, serie, scenari. © Roberto Di Flumeri
package com.parly.app.ui.schermate

import com.parly.app.i18n.tr
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parly.app.R
import com.parly.app.dominio.Abitudine
import com.parly.app.dominio.Scenari
import com.parly.app.dominio.Scenario
import com.parly.app.ui.Colori
import com.parly.app.ui.ParlyViewModel
import com.parly.app.ui.Schermata
import com.parly.app.ui.UiStato
import com.parly.app.ui.componenti.Anello
import com.parly.app.ui.componenti.Copyright
import com.parly.app.ui.componenti.Etichetta
import com.parly.app.ui.componenti.Scheda
import com.parly.app.ui.componenti.TitoloSezione
import java.time.LocalTime

@Composable
fun SchermataHome(stato: UiStato, vm: ParlyViewModel) {
    val imp = stato.impostazioni
    val avanzamento = Abitudine.avanzamento(stato.secondiOggi, imp.obiettivoMinuti)
    val saluto = when (LocalTime.now().hour) { in 5..12 -> "Good morning"; in 13..17 -> "Good afternoon"; else -> "Good evening" }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (imp.nome.isBlank()) "$saluto!" else "$saluto, ${imp.nome}!", style = MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Etichetta(tr("Level ${imp.livello.codice}", "Livello ${imp.livello.codice}"))
                    Etichetta(tr("Free", "Gratis"), Color(0xFFE3F6E8), Color(0xFF1E7B3A))
                }
            }
            Image(painterResource(R.drawable.parly_avatar), null, Modifier.size(64.dp).clip(RoundedCornerShape(50)).background(Colori.Celeste))
        }

        Spacer(Modifier.height(16.dp))
        // Obiettivo del giorno
        Scheda(Modifier.fillMaxWidth(), colore = Colori.BluNotte, padding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Anello(avanzamento, 104.dp, 11.dp, if (avanzamento >= 1f) Colori.Arancio else Color(0xFF5B9BFF), Color(0x33FFFFFF)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${stato.secondiOggi / 60}", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                        Text(tr("of ${imp.obiettivoMinuti} min", "di ${imp.obiettivoMinuti} min"), color = Color(0xCCFFFFFF), fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (avanzamento >= 1f) tr("Goal reached! 🎉", "Obiettivo raggiunto! 🎉") else tr("Your goal for today", "Il tuo obiettivo di oggi"),
                        color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(tr("🔥 ${stato.serie}-day streak", "🔥 ${stato.serie} ${if (stato.serie == 1) "giorno" else "giorni"} di fila"), color = Colori.Arancio, fontWeight = FontWeight.Bold)
                    Text(tr("📚 ${stato.daRipassare.size} words to review", "📚 ${stato.daRipassare.size} parole da ripassare"), color = Color(0xCCFFFFFF), fontSize = 14.sp,
                        modifier = Modifier.padding(top = 2.dp).clickable { vm.vai(Schermata.PAROLE) })
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        // Avvio rapido: chiacchiere libere
        val libera = Scenari.perId("libera")
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(Brush.horizontalGradient(listOf(Colori.Blu, Color(0xFF3D8BFF))))
                .clickable { vm.avviaChiamata(libera) }.padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Call Parly", "Chiama Parly"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text(tr("Free chat, right now", "Chiacchiere libere, subito"), color = Color(0xDDFFFFFF))
                }
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(50)).background(Colori.Arancio), contentAlignment = Alignment.Center) {
                    Text("📞", fontSize = 24.sp)
                }
            }
        }

        TitoloSezione(tr("Choose a scenario", "Scegli uno scenario"), Modifier.padding(top = 10.dp))
        Scenari.tutti.filter { it.id != "libera" }.chunked(2).forEach { riga ->
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                riga.forEach { s -> SchedaScenario(s, Modifier.weight(1f)) { vm.avviaChiamata(s) } }
                if (riga.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        if (stato.sessioni.isNotEmpty()) {
            TitoloSezione(tr("Recent sessions", "Ultime sessioni"))
            stato.sessioni.take(3).forEach { s ->
                val sc = Scenari.perId(s.scenarioId)
                Scheda(Modifier.fillMaxWidth().padding(bottom = 8.dp), padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(sc.emoji, fontSize = 22.sp, modifier = Modifier.width(36.dp))
                        Column(Modifier.weight(1f)) {
                            Text(sc.titolo, style = MaterialTheme.typography.titleMedium)
                            Text(
                                tr("${Abitudine.formatoMinuti(s.secondi)} min · ${s.battute} lines · ${s.revisione.errori.size} corrections", "${Abitudine.formatoMinuti(s.secondi)} min · ${s.battute} battute · ${s.revisione.errori.size} correzioni"),
                                color = Colori.TestoSoft, fontSize = 13.sp,
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Colori.Bordo,
                            modifier = Modifier.clickable { vm.avviaChiamata(sc) })
                    }
                }
            }
        }
        Copyright()
    }
}

@Composable
private fun SchedaScenario(s: Scenario, modifier: Modifier, onClick: () -> Unit) {
    Scheda(modifier.clickable(onClick = onClick), padding = 14.dp) {
        Column(Modifier.fillMaxWidth().height(112.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Colori.Celeste), contentAlignment = Alignment.Center) {
                Text(s.emoji, fontSize = 22.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(s.titolo, style = MaterialTheme.typography.titleMedium)
            Text(s.sottotitolo, color = Colori.TestoSoft, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2)
        }
    }
}
