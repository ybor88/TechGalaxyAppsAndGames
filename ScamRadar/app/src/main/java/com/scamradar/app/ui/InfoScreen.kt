// Copyright © Roberto Di Flumeri
package com.scamradar.app.ui

import com.scamradar.app.i18n.tr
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
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, tr("Back", "Indietro"), tint = C.text) }
            Text(tr("How it works", "Come funziona"), color = C.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        VSpace(6)
        Panel(title = tr("The traffic light", "Il semaforo")) {
            Bullet(C.green, tr("Safe", "Sicuro"), tr("No suspicious signs. It's not a guarantee: if they ask for money or codes, always check.", "Nessun segnale sospetto. Non è una garanzia: se ti chiedono soldi o codici, verifica sempre."))
            Bullet(C.yellow, tr("Caution", "Attenzione"), tr("Some things are unclear. Don't rush and check through a channel you know.", "Ci sono elementi poco chiari. Non agire di fretta e verifica con un canale che conosci."))
            Bullet(C.red, tr("Likely scam", "Truffa probabile"), tr("It has the typical signs of a scam. Don't click and don't reply.", "Ci sono i segnali tipici delle truffe. Non cliccare e non rispondere."))
        }
        VSpace(12)
        Panel(title = tr("What it checks", "Cosa controlla")) {
            Bullet(C.cyan, tr("The text", "Il testo"), tr("The typical phrases of the most common scams in Italy: fake parcel, fake bank or Poste, \"mum, I changed my number\", investments, job offers, prizes, fines, bills, locked accounts, classified ads.", "Le frasi tipiche delle truffe più diffuse in Italia: falso pacco, finta banca o Poste, \"mamma ho cambiato numero\", investimenti, offerte di lavoro, premi, multe, bollette, account bloccati, annunci."))
            Bullet(C.cyan, tr("The links", "I link"), tr("Sites imitating well-known companies, deceptive letters, shortened links, free platforms, risky extensions.", "Siti che imitano aziende note, lettere ingannevoli, link accorciati, piattaforme gratuite, estensioni a rischio."))
            Bullet(C.cyan, tr("Online (if enabled)", "Online (se attivo)"), tr("How long the site has existed, whether it's on public phishing-site lists (Phishing Army, OpenPhish) and where a shortened link leads.", "Da quanto tempo esiste il sito, se è nelle liste pubbliche dei siti di phishing (Phishing Army, OpenPhish) e dove porta un link accorciato."))
            Bullet(C.cyan, tr("Screenshots", "Gli screenshot"), tr("Text in images is read on the phone.", "Il testo delle immagini viene letto sul telefono."))
        }
        VSpace(12)
        Panel(title = "Privacy") {
            Bullet(C.green, null, tr("The message you analyse stays on your phone: it's never sent to any server.", "Il messaggio che analizzi resta sul tuo telefono: non viene mai inviato a nessun server."))
            Bullet(C.green, null, tr("Screenshots are read on the phone and are not saved.", "Gli screenshot vengono letti sul telefono e non vengono salvati."))
            Bullet(C.green, null, tr("With online checks only the site name (for example example.com) is sent to domain registries. The suspicious site is never opened.", "Con i controlli online viaggia solo il nome del sito (per esempio esempio.com) verso i registri dei domini. Il sito sospetto non viene mai aperto."))
            Bullet(C.green, null, tr("No sign-up, no ads, no tracking.", "Nessuna registrazione, nessuna pubblicità, nessun tracciamento."))
            Bullet(C.green, null, tr("ScamRadar never reports anything on its own: it tells you who you can report the message to, and you decide.", "ScamRadar non segnala mai niente da solo: ti dice a chi puoi segnalare il messaggio e decidi tu."))
        }
        VSpace(12)
        Panel(title = tr("Limits", "I limiti")) {
            Bullet(C.yellow, null, tr("ScamRadar helps you decide but can't recognise every scam: scammers change their messages often.", "ScamRadar ti aiuta a decidere ma non può riconoscere ogni truffa: i truffatori cambiano spesso i messaggi."))
            Bullet(C.yellow, null, tr("When in doubt, call the company or the person yourself on a number you already know.", "Nel dubbio, chiama tu l'azienda o la persona a un numero che conosci già."))
        }
        VSpace(12)
        Panel(title = tr("Other free tools", "Altri strumenti gratuiti")) {
            Bullet(C.violet, null, tr("ScamRadar is one of the AIForge community's free projects.", "ScamRadar fa parte dei progetti gratuiti della community AIForge."))
            TextButton(onClick = { onOpenUrl(COMMUNITY_URL) }) { Text("aiforge-community.it", color = C.cyan) }
        }
        Copyright()
    }
}
