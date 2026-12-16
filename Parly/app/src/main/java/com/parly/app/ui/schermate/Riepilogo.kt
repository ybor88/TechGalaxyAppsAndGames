// Parly — fine sessione: correzioni gentili e parole nuove. © Roberto Di Flumeri
package com.parly.app.ui.schermate

import com.parly.app.i18n.tr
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parly.app.dominio.Abitudine
import com.parly.app.dominio.Correzione
import com.parly.app.ui.Colori
import com.parly.app.ui.ParlyViewModel
import com.parly.app.ui.Schermata
import com.parly.app.ui.UiStato
import com.parly.app.ui.componenti.Copyright
import com.parly.app.ui.componenti.Scheda
import com.parly.app.ui.componenti.TitoloSezione

@Composable
fun SchermataRiepilogo(stato: UiStato, vm: ParlyViewModel) {
    val r = stato.riepilogo ?: return
    Column(Modifier.fillMaxSize().background(Colori.Sfondo).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(18.dp)) {
        Text(tr("Session complete! 🎉", "Sessione completata! 🎉"), style = MaterialTheme.typography.headlineMedium)
        Text("${r.scenario.emoji} ${r.scenario.titolo}", color = Colori.TestoSoft, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Numero(Abitudine.formatoMinuti(r.secondi), "durata", Modifier.weight(1f))
            Numero("${r.battute}", "battute", Modifier.weight(1f))
            Numero("${r.paroleDette}", tr("words spoken", "parole dette"), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Scheda(Modifier.fillMaxWidth(), colore = Colori.BluNotte) {
            Text(tr("🔥 Streak: ${stato.serie} ${if (stato.serie == 1) "day" else "days"} · today ${stato.secondiOggi / 60} of ${stato.impostazioni.obiettivoMinuti} minutes", "🔥 Serie: ${stato.serie} ${if (stato.serie == 1) "giorno" else "giorni"} · oggi ${stato.secondiOggi / 60} di ${stato.impostazioni.obiettivoMinuti} minuti"),
                color = Color.White, fontWeight = FontWeight.Bold)
        }

        when {
            r.caricamento -> Column(Modifier.fillMaxWidth().padding(36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Colori.Blu)
                Text(tr("Preparing your corrections…", "Sto preparando le tue correzioni…"), color = Colori.TestoSoft, modifier = Modifier.padding(top = 12.dp))
            }
            r.errore != null -> Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(r.errore, color = Colori.Rosso, textAlign = TextAlign.Center)
                OutlinedButton(onClick = { vm.correggi() }, modifier = Modifier.padding(top = 10.dp)) { Text(tr("Try again", "Riprova")) }
            }
            r.revisione != null -> {
                val rev = r.revisione
                if (rev.commento.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Scheda(Modifier.fillMaxWidth(), colore = Colori.Celeste) {
                        Row {
                            Text("🤖", fontSize = 24.sp, modifier = Modifier.width(38.dp))
                            Text(rev.commento, color = Colori.BluScuro)
                        }
                    }
                }
                TitoloSezione(if (rev.errori.isEmpty()) tr("No mistakes: perfect!", "Nessun errore: perfetto!") else tr("Your corrections (${rev.errori.size})", "Le tue correzioni (${rev.errori.size})"), Modifier.padding(top = 10.dp))
                rev.errori.forEach { e -> SchedaCorrezione(e) { vm.parlaParola(e.corretta) } }
                if (rev.parole.isNotEmpty()) {
                    TitoloSezione(tr("New words to review", "Parole nuove da ripassare"))
                    rev.parole.forEach { p ->
                        Scheda(Modifier.fillMaxWidth().padding(bottom = 8.dp), padding = 14.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.parola, style = MaterialTheme.typography.titleMedium, color = Colori.BluScuro)
                                    Text(p.significato, color = Colori.Testo)
                                    if (p.esempio.isNotBlank()) Text("“${p.esempio}”", color = Colori.TestoSoft, fontSize = 13.sp)
                                }
                                Icon(Icons.Rounded.VolumeUp, tr("Listen", "Ascolta"), tint = Colori.Blu,
                                    modifier = Modifier.size(28.dp).clickable { vm.parlaParola(p.parola) })
                            }
                        }
                    }
                    Text(tr("You'll find them in the Words section.", "Le trovi nella sezione Parole."), color = Colori.TestoSoft, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        BottonePrincipale(tr("Back to home", "Torna alla home"), abilitato = !r.caricamento) { vm.vai(Schermata.HOME) }
        OutlinedButton(
            onClick = { vm.avviaChiamata(r.scenario) }, enabled = !r.caricamento,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp), shape = RoundedCornerShape(18.dp),
        ) { Text(tr("Repeat the scenario", "Ripeti lo scenario"), fontWeight = FontWeight.Bold) }
        Copyright()
    }
}

@Composable
private fun Numero(valore: String, etichetta: String, modifier: Modifier) {
    Scheda(modifier, padding = 12.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valore, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Colori.Blu)
            Text(etichetta, fontSize = 12.sp, color = Colori.TestoSoft)
        }
    }
}

@Composable
private fun SchedaCorrezione(e: Correzione, ascolta: () -> Unit) {
    Scheda(Modifier.fillMaxWidth().padding(bottom = 10.dp), padding = 14.dp) {
        Column {
            Row(verticalAlignment = Alignment.Top) {
                Text("✗", color = Colori.Rosso, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(22.dp))
                Text(e.frase, color = Colori.TestoSoft, textDecoration = TextDecoration.LineThrough)
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("✓", color = Colori.Verde, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(22.dp))
                Text(e.corretta, color = Colori.Testo, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.VolumeUp, tr("Listen", "Ascolta"), tint = Colori.Blu, modifier = Modifier.size(26.dp).clickable(onClick = ascolta))
            }
            if (e.spiegazione.isNotBlank()) {
                Text(
                    e.spiegazione, fontSize = 14.sp, color = Colori.BluScuro,
                    modifier = Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Colori.Celeste).padding(10.dp),
                )
            }
        }
    }
}
