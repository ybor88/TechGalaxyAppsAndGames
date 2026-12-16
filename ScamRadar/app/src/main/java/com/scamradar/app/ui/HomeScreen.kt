// Copyright © Roberto Di Flumeri
package com.scamradar.app.ui

import com.scamradar.app.i18n.LanguageSwitch
import com.scamradar.app.i18n.tr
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scamradar.app.R
import com.scamradar.app.engine.Examples

@Composable
fun HomeScreen(
    input: String,
    onInput: (String) -> Unit,
    busy: String?,
    error: String?,
    online: Boolean,
    onOnline: (Boolean) -> Unit,
    onPaste: () -> Unit,
    onScreenshot: () -> Unit,
    onAnalyze: () -> Unit,
    onInfo: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
            LanguageSwitch(accent = C.cyan, onAccent = C.bg, textColor = C.text, background = C.card)
        }
        Image(painterResource(R.drawable.logo_full), contentDescription = "ScamRadar", modifier = Modifier.size(150.dp))
        Text(tr("Check before you click", "Controlla prima di cliccare"), color = C.cyan, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(
            tr("I'll tell you in seconds whether a message is a scam.", "Ti dico in pochi secondi se un messaggio è una truffa."),
            color = C.muted, fontSize = 14.sp, textAlign = TextAlign.Center,
        )
        VSpace(16)

        Panel {
            OutlinedTextField(
                value = input,
                onValueChange = onInput,
                modifier = Modifier.fillMaxWidth(),
                minLines = 6,
                maxLines = 14,
                placeholder = { Text(tr("Paste the SMS, email, WhatsApp message or link here…", "Incolla qui l'SMS, l'email, il messaggio WhatsApp o il link…"), color = C.muted) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = C.cyan, unfocusedBorderColor = C.border,
                    focusedContainerColor = C.bg, unfocusedContainerColor = C.bg, cursorColor = C.cyan,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SmallAction(Icons.Filled.ContentPaste, tr("Paste", "Incolla"), Modifier.weight(1f), onPaste)
                SmallAction(Icons.Filled.Image, "Screenshot", Modifier.weight(1f), onScreenshot)
                SmallAction(Icons.Filled.Close, tr("Clear", "Cancella"), Modifier.weight(1f)) { onInput("") }
            }
            if (busy != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = C.cyan, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(busy, color = C.muted, fontSize = 14.sp)
                }
            }
            if (error != null) Text(error, color = C.red, fontSize = 14.sp)
        }
        VSpace(16)

        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(C.brand)
                .clickable(enabled = busy == null, onClick = onAnalyze),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shield, null, tint = C.bg)
                Spacer(Modifier.width(10.dp))
                Text(tr("Analyse", "Analizza"), color = C.bg, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            }
        }
        VSpace(16)

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Share, null, tint = C.cyan)
                Spacer(Modifier.width(10.dp))
                Text(tr("Even faster", "Ancora più veloce"), color = C.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Text(
                tr("In WhatsApp, Telegram, SMS or email, long-press the message and choose Share → ScamRadar. ", "Da WhatsApp, Telegram, SMS o email tieni premuto il messaggio e scegli Condividi → ScamRadar. ") +
                    tr("You can also select some text and tap ScamRadar in the menu, or share a screenshot.", "Puoi anche selezionare un testo e toccare ScamRadar nel menu, o condividere uno screenshot."),
                color = C.muted, fontSize = 14.sp, lineHeight = 20.sp,
            )
        }
        VSpace(12)

        Panel(title = tr("Try an example", "Prova con un esempio")) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Examples.all.forEach { (label, text) ->
                    OutlinedButton(
                        onClick = { onInput(text) },
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
                    ) { Text(label, color = C.text, fontSize = 13.sp, maxLines = 1) }
                }
            }
        }
        VSpace(12)

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Check links online", "Controlla i link online"), color = C.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(
                        tr("Site age, dangerous-site lists, shortened links. Only the site name is sent, never the message.", "Età del sito, liste dei siti pericolosi, link accorciati. Viaggia solo il nome del sito, mai il messaggio."),
                        color = C.muted, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = online, onCheckedChange = onOnline,
                    colors = SwitchDefaults.colors(checkedTrackColor = C.cyan, checkedThumbColor = C.bg),
                )
            }
        }
        VSpace(6)
        TextButton(onClick = onInfo) {
            Icon(Icons.Filled.Info, null, tint = C.cyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("How it works and privacy", "Come funziona e privacy"), color = C.cyan)
        }
        Copyright()
    }
}

@Composable
private fun SmallAction(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp)) {
        Icon(icon, null, tint = C.cyan, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = C.text, fontSize = 13.sp, maxLines = 1)
    }
}
