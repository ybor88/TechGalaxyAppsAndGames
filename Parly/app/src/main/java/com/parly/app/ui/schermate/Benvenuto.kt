// Parly — primo avvio: come funziona, livello, chiave IA. © Roberto Di Flumeri
package com.parly.app.ui.schermate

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
    var chiave by remember { mutableStateOf(iniziali.chiaveApi) }

    Column(
        Modifier.fillMaxSize().background(Colori.Sfondo).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (passo) {
            0 -> {
                Image(painterResource(R.drawable.parly_logo), "Parly", Modifier.fillMaxWidth(0.82f).padding(top = 8.dp))
                Spacer(Modifier.height(18.dp))
                Punto("🎙️", "Parli a voce", "Premi il microfono e parla in inglese: la tua voce diventa testo.")
                Punto("🤖", "Il robot ti risponde a voce", "Risposte rapide e naturali, come in una telefonata vera.")
                Punto("🧭", "Scenari pratici", "Colloquio, meeting, call con un cliente, aeroporto, ristorante, chiacchiere libere.")
                Punto("✅", "Correzione gentile", "Nessuna interruzione: a fine sessione vedi gli errori, la frase corretta e la spiegazione in italiano.")
                Punto("🔥", "10 minuti al giorno", "Serie di giorni consecutivi e nuove parole da ripassare.")
                Spacer(Modifier.height(16.dp))
                BottonePrincipale("Iniziamo") { passo = 1 }
            }
            1 -> {
                Text("Come ti chiami?", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(nome, { nome = it }, Modifier.fillMaxWidth(), placeholder = { Text("Il tuo nome") }, singleLine = true,
                    shape = RoundedCornerShape(16.dp))
                Spacer(Modifier.height(24.dp))
                Text("Qual è il tuo livello?", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth())
                Text("Il robot adatta parole e velocità. Puoi cambiarlo quando vuoi.", color = Colori.TestoSoft,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp))
                Livello.entries.forEach { l ->
                    SceltaLivello(l, l == livello) { livello = l }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(16.dp))
                BottonePrincipale("Avanti") { passo = 2 }
            }
            else -> {
                Text("Intelligenza artificiale", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth())
                Text(
                    "Parly è gratis: conversazioni e correzioni con l'IA funzionano subito, senza configurare niente " +
                        "(fino a circa 3–4 sessioni al giorno). Hai una chiave API di Anthropic? Incollala qui per usare Parly senza limiti: resta solo su questo telefono.",
                    color = Colori.TestoSoft, modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp),
                )
                OutlinedTextField(
                    chiave, { chiave = it.trim() }, Modifier.fillMaxWidth(), placeholder = { Text("sk-ant-...") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false), shape = RoundedCornerShape(16.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Non hai una chiave? Lascia vuoto e inizia: è tutto gratis. Finite le conversazioni gratuite del giorno, continui con dialoghi preparati fino al giorno dopo.",
                    color = Colori.TestoSoft, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(24.dp))
                BottonePrincipale("Inizia a parlare") {
                    fine(iniziali.copy(nome = nome, livello = livello, chiaveApi = chiave))
                }
                Text("Indietro", color = Colori.Blu, fontWeight = FontWeight.Bold,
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
