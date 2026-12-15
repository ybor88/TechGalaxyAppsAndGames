// Copyright © Roberto Di Flumeri
package com.scamradar.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val COMMUNITY_URL = "https://www.aiforge-community.it/community"

@Composable
fun InfoScreen(onBack: () -> Unit, onOpenUrl: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Indietro", tint = C.text) }
            Text("Come funziona", color = C.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        VSpace(6)
        Panel(title = "Il semaforo") {
            Bullet(C.green, "Sicuro", "Nessun segnale sospetto. Non è una garanzia: se ti chiedono soldi o codici, verifica sempre.")
            Bullet(C.yellow, "Attenzione", "Ci sono elementi poco chiari. Non agire di fretta e verifica con un canale che conosci.")
            Bullet(C.red, "Truffa probabile", "Ci sono i segnali tipici delle truffe. Non cliccare e non rispondere.")
        }
        VSpace(12)
        Panel(title = "Cosa controlla") {
            Bullet(C.cyan, "Il testo", "Le frasi tipiche delle truffe più diffuse in Italia: falso pacco, finta banca o Poste, \"mamma ho cambiato numero\", investimenti, offerte di lavoro, premi, multe, bollette, account bloccati, annunci.")
            Bullet(C.cyan, "I link", "Siti che imitano aziende note, lettere ingannevoli, link accorciati, piattaforme gratuite, estensioni a rischio.")
            Bullet(C.cyan, "Online (se attivo)", "Da quanto tempo esiste il sito, se è nelle liste pubbliche dei siti di phishing (Phishing Army, OpenPhish) e dove porta un link accorciato.")
            Bullet(C.cyan, "Gli screenshot", "Il testo delle immagini viene letto sul telefono.")
        }
        VSpace(12)
        Panel(title = "Privacy") {
            Bullet(C.green, null, "Il messaggio che analizzi resta sul tuo telefono: non viene mai inviato a nessun server.")
            Bullet(C.green, null, "Gli screenshot vengono letti sul telefono e non vengono salvati.")
            Bullet(C.green, null, "Con i controlli online viaggia solo il nome del sito (per esempio esempio.com) verso i registri dei domini. Il sito sospetto non viene mai aperto.")
            Bullet(C.green, null, "Nessuna registrazione, nessuna pubblicità, nessun tracciamento.")
            Bullet(C.green, null, "ScamRadar non segnala mai niente da solo: ti dice a chi puoi segnalare il messaggio e decidi tu.")
        }
        VSpace(12)
        Panel(title = "I limiti") {
            Bullet(C.yellow, null, "ScamRadar ti aiuta a decidere ma non può riconoscere ogni truffa: i truffatori cambiano spesso i messaggi.")
            Bullet(C.yellow, null, "Nel dubbio, chiama tu l'azienda o la persona a un numero che conosci già.")
        }
        VSpace(12)
        Panel(title = "Altri strumenti gratuiti") {
            Bullet(C.violet, null, "ScamRadar fa parte dei progetti gratuiti della community AIForge.")
            TextButton(onClick = { onOpenUrl(COMMUNITY_URL) }) { Text("aiforge-community.it", color = C.cyan) }
        }
        Copyright()
    }
}
