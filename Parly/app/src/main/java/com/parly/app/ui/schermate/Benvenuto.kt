// Parly — primo avvio: come funziona, livello, chiave IA. © Roberto Di Flumeri
package com.parly.app.ui.schermate

import com.parly.app.i18n.LanguageSwitch
import com.parly.app.i18n.tr
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parly.app.R
import com.parly.app.dati.Impostazioni
import com.parly.app.dominio.Livello
import com.parly.app.ui.Colori
import com.parly.app.ui.componenti.Copyright

@Composable
fun SchermataBenvenuto(iniziali: Impostazioni, fine: (Impostazioni) -> Unit) {
    var passo by remember { mutableIntStateOf(0) }
    var nome by remember { mutableStateOf(iniziali.nome) }
    var livello by remember { mutableStateOf(iniziali.livello) }

    Column(
        Modifier.fillMaxSize().background(Colori.Sfondo).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (passo) {
            0 -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    LanguageSwitch(accent = Colori.Blu, onAccent = Color.White, textColor = Colori.Testo, background = Colori.Celeste)
                }
                Image(painterResource(R.drawable.parly_logo), "Parly", Modifier.fillMaxWidth(0.82f).padding(top = 8.dp))
                Spacer(Modifier.height(18.dp))
                Punto("🎙️", tr("You speak out loud", "Parli a voce"), tr("Press the microphone and speak English: your voice becomes text.", "Premi il microfono e parla in inglese: la tua voce diventa testo."))
                Punto("🤖", tr("The robot answers out loud", "Il robot ti risponde a voce"), tr("Quick, natural replies, like a real phone call.", "Risposte rapide e naturali, come in una telefonata vera."))
                Punto("🧭", tr("Practical scenarios", "Scenari pratici"), tr("Interview, meeting, client call, airport, restaurant, free chat.", "Colloquio, meeting, call con un cliente, aeroporto, ristorante, chiacchiere libere."))
                Punto("✅", tr("Gentle correction", "Correzione gentile"), tr("No interruptions: at the end of the session you see your mistakes, the correct sentence and an explanation.", "Nessuna interruzione: a fine sessione vedi gli errori, la frase corretta e la spiegazione in italiano."))
                Punto("🔥", tr("10 minutes a day", "10 minuti al giorno"), tr("Daily streaks and new words to review.", "Serie di giorni consecutivi e nuove parole da ripassare."))
                Spacer(Modifier.height(16.dp))
                BottonePrincipale(tr("Let's start", "Iniziamo")) { passo = 1 }
            }
            1 -> {
                Text(tr("What's your name?", "Come ti chiami?"), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(nome, { nome = it }, Modifier.fillMaxWidth(), placeholder = { Text(tr("Your name", "Il tuo nome")) }, singleLine = true,
                    shape = RoundedCornerShape(16.dp))
                Spacer(Modifier.height(24.dp))
                Text(tr("What's your level?", "Qual è il tuo livello?"), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth())
                Text(tr("The robot adapts words and speed. You can change it any time.", "Il robot adatta parole e velocità. Puoi cambiarlo quando vuoi."), color = Colori.TestoSoft,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp))
                Livello.entries.forEach { l ->
                    SceltaLivello(l, l == livello) { livello = l }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(16.dp))
                BottonePrincipale(tr("Next", "Avanti")) { passo = 2 }
            }
            else -> {
                Text(tr("Artificial intelligence", "Intelligenza artificiale"), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth())
                Text(
                    tr("Parly is free: AI conversations and corrections work right away, with no account and nothing to set up. ", "Parly è gratis: conversazioni e correzioni con l'IA funzionano subito, senza account e senza configurare niente. ") +
                        tr("You can do about 3–4 sessions a day; after that you continue with prepared dialogues until the next day.", "Puoi fare circa 3–4 sessioni al giorno; dopo continui con dialoghi preparati fino al giorno dopo."),
                    color = Colori.TestoSoft, modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp),
                )
                Spacer(Modifier.height(24.dp))
                BottonePrincipale(tr("Start talking", "Inizia a parlare")) {
                    fine(iniziali.copy(nome = nome, livello = livello))
                }
                Text(tr("Back", "Indietro"), color = Colori.Blu, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(16.dp).clickable { passo = 1 })
            }
        }
        Copyright()
    }
}

@Composable
private fun Punto(emoji: String, titolo: String, testo: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Top) {
        Text(emoji, fontSize = 24.sp, modifier = Modifier.width(40.dp))
        Column {
            Text(titolo, style = MaterialTheme.typography.titleMedium)
            Text(testo, color = Colori.TestoSoft, fontSize = 14.sp)
        }
    }
}

@Composable
fun SceltaLivello(l: Livello, scelto: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(if (scelto) Colori.Celeste else Color.White)
            .border(if (scelto) 2.dp else 1.dp, if (scelto) Colori.Blu else Colori.Bordo, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            l.codice, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color.White, textAlign = TextAlign.Center,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (scelto) Colori.Blu else Colori.TestoSoft)
                .padding(horizontal = 10.dp, vertical = 8.dp).width(30.dp),
        )
        Column {
            Text(l.nome, style = MaterialTheme.typography.titleMedium)
            Text(l.descrizione, color = Colori.TestoSoft, fontSize = 13.sp)
        }
    }
}

@Composable
fun BottonePrincipale(testo: String, modifier: Modifier = Modifier, abilitato: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick, modifier.fillMaxWidth().height(56.dp), enabled = abilitato, shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Colori.Blu),
    ) { Text(testo, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
}
