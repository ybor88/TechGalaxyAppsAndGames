// Parly — ripasso delle parole nuove (schede con ripetizione dilazionata). © Roberto Di Flumeri
package com.parly.app.ui.schermate

import com.parly.app.i18n.L10n
import com.parly.app.i18n.tr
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parly.app.dominio.Ripasso
import com.parly.app.ui.Colori
import com.parly.app.ui.ParlyViewModel
import com.parly.app.ui.UiStato
import com.parly.app.ui.componenti.Copyright
import com.parly.app.ui.componenti.Etichetta
import com.parly.app.ui.componenti.Scheda
import com.parly.app.ui.componenti.TitoloSezione
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SchermataParole(stato: UiStato, vm: ParlyViewModel) {
    val daRipassare = stato.daRipassare
    var girata by remember { mutableStateOf(false) }
    val formato = remember(L10n.lang) { DateTimeFormatter.ofPattern("d MMM", if (L10n.isIt) Locale.ITALIAN else Locale.ENGLISH) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Text(tr("Words", "Parole"), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 14.dp))
        Text(tr("New expressions from your conversations. Review them every day: they come back just as you're about to forget them.", "Le espressioni nuove delle tue conversazioni. Ripassale ogni giorno: tornano quando stai per dimenticarle."),
            color = Colori.TestoSoft, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))

        val corrente = daRipassare.firstOrNull()
        if (corrente == null) {
            Scheda(Modifier.fillMaxWidth(), colore = Colori.Celeste, padding = 22.dp) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("✅", fontSize = 34.sp)
                    Text(
                        if (stato.parole.isEmpty()) tr("No words yet: have a conversation and new words will show up here.", "Nessuna parola ancora: fai una conversazione e le parole nuove arriveranno qui.")
                        else tr("Today's review is done!", "Ripasso di oggi completato!"),
                        textAlign = TextAlign.Center, color = Colori.BluScuro, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        } else {
            Text(tr("To review today: ${daRipassare.size}", "Da ripassare oggi: ${daRipassare.size}"), fontWeight = FontWeight.Bold, color = Colori.Blu)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.fillMaxWidth().heightIn(min = 210.dp).clip(RoundedCornerShape(26.dp))
                    .background(Brush.verticalGradient(listOf(Colori.Blu, Colori.BluScuro)))
                    .clickable { girata = !girata }.padding(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(corrente.parola, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        Icon(Icons.Rounded.VolumeUp, tr("Listen", "Ascolta"), tint = Color.White,
                            modifier = Modifier.padding(start = 10.dp).size(28.dp).clickable { vm.parlaParola(corrente.parola) })
                    }
                    Spacer(Modifier.height(14.dp))
                    if (girata) {
                        Text(corrente.significato, color = Colori.Arancio, fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        if (corrente.esempio.isNotBlank()) {
                            Text("“${corrente.esempio}”", color = Color(0xDDFFFFFF), textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 8.dp).clickable { vm.parlaParola(corrente.esempio) })
                        }
                    } else {
                        Text(tr("Remember what it means? Tap to flip", "Ricordi cosa significa? Tocca per girare"), color = Color(0xAAFFFFFF))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { vm.rispostaParola(corrente, false); girata = false }, modifier = Modifier.weight(1f).height(54.dp),
                    shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE4E5), contentColor = Colori.Rosso),
                ) { Text(tr("I didn't know it", "Non la sapevo"), fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { vm.rispostaParola(corrente, true); girata = false }, modifier = Modifier.weight(1f).height(54.dp),
                    shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = Colori.Verde),
                ) { Text(tr("I knew it", "La sapevo"), fontWeight = FontWeight.Bold) }
            }
        }

        if (stato.parole.isNotEmpty()) {
            val imparate = stato.parole.count { it.imparata }
            TitoloSezione(tr("All words (${stato.parole.size})", "Tutte le parole (${stato.parole.size})"), Modifier.padding(top = 14.dp))
            if (imparate > 0) Text(tr("Learned: $imparate", "Imparate: $imparate"), color = Colori.Verde, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            stato.parole.sortedBy { it.prossimo }.forEach { p ->
                Scheda(Modifier.fillMaxWidth().padding(bottom = 8.dp), padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.parola, style = MaterialTheme.typography.titleMedium)
                            Text(p.significato, color = Colori.TestoSoft, fontSize = 13.sp)
                        }
                        when {
                            p.imparata -> Etichetta(tr("Learned", "Imparata"), Color(0xFFDDF6EC), Colori.Verde)
                            p.daRipassare(stato.oggi) -> Etichetta(tr("Today", "Oggi"), Color(0xFFFFF1DC), Color(0xFFB86400))
                            else -> Etichetta("${p.prossimo.format(formato)} · ${p.scatola}/${Ripasso.INTERVALLI.size}")
                        }
                        Icon(Icons.Rounded.DeleteOutline, tr("Delete", "Elimina"), tint = Colori.TestoSoft,
                            modifier = Modifier.padding(start = 8.dp).size(22.dp).clickable { vm.eliminaParola(p) })
                    }
                }
            }
        }
        Copyright()
    }
}
