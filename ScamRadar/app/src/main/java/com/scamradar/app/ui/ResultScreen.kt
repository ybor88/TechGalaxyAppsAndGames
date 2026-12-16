// Copyright © Roberto Di Flumeri
package com.scamradar.app.ui

import com.scamradar.app.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scamradar.app.engine.Advice
import com.scamradar.app.engine.Analysis
import com.scamradar.app.engine.LinkReport
import com.scamradar.app.engine.Severity
import com.scamradar.app.engine.Verdict

@Composable
fun ResultScreen(
    a: Analysis,
    onlineRunning: Boolean,
    onlineEnabled: Boolean,
    onBack: () -> Unit,
    onShare: () -> Unit,
) {
    val color = verdictColor(a.verdict)
    // Pop-up "A chi segnalarlo": si apre da solo una volta quando il verdetto è giallo o rosso
    // (anche se lo diventa dopo i controlli online). ScamRadar non segnala niente: decide l'utente.
    var showReport by remember { mutableStateOf(false) }
    var reportShown by remember { mutableStateOf(false) }
    LaunchedEffect(a.verdict) {
        if (a.verdict != Verdict.SAFE && !reportShown) {
            showReport = true
            reportShown = true
        }
    }
    if (showReport) ReportDialog(Advice.reportChannels(a.types)) { showReport = false }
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
            Text(tr("Result", "Risultato"), color = C.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        VSpace(6)

        // Semaforo
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(C.card)
                .border(2.dp, color.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Verdict.entries.forEach { v ->
                    val on = v == a.verdict
                    Box(
                        Modifier
                            .size(if (on) 34.dp else 22.dp)
                            .clip(CircleShape)
                            .background(if (on) verdictColor(v) else verdictColor(v).copy(alpha = 0.18f))
                            .align(Alignment.CenterVertically),
                    )
                }
            }
            VSpace(14)
            Icon(
                when (a.verdict) {
                    Verdict.SAFE -> Icons.Filled.CheckCircle
                    Verdict.CAUTION -> Icons.Filled.Warning
                    Verdict.SCAM -> Icons.Filled.Dangerous
                },
                null, tint = color, modifier = Modifier.size(56.dp),
            )
            Text(a.verdict.title, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp)
            Text(a.verdict.subtitle, color = C.text, fontSize = 16.sp, textAlign = TextAlign.Center)
            if (a.types.isNotEmpty()) {
                VSpace(10)
                a.types.forEach { t ->
                    Text(
                        t.label, color = C.text, fontSize = 13.sp,
                        modifier = Modifier
                            .padding(2.dp)
                            .clip(RoundedCornerShape(50))
                            .background(C.cardHi)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }
        if (onlineRunning) {
            VSpace(10)
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = C.cyan, trackColor = C.cardHi)
            Text(tr("Checking links online…", "Controllo dei link online in corso…"), color = C.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        }
        VSpace(14)

        val reasons = a.findings
        Panel(title = tr("Why", "Perché")) {
            if (reasons.isEmpty()) {
                Bullet(C.green, tr("No suspicious signs", "Nessun segnale sospetto"), tr("The text has no typical scam phrases and no dangerous links.", "Nel testo non ci sono frasi tipiche delle truffe e non ci sono link pericolosi."))
            } else {
                reasons.forEach { Bullet(severityColor(it.severity), it.title, it.detail) }
            }
        }

        if (a.links.isNotEmpty()) {
            VSpace(12)
            Panel(title = tr("Link check", "Controllo dei link")) {
                a.links.forEach { LinkCard(it, onlineEnabled) }
            }
        }

        a.advice.forEach { section ->
            VSpace(12)
            Panel(title = section.title) {
                section.items.forEach { Bullet(C.cyan, null, it) }
            }
        }

        VSpace(12)
        Panel(title = tr("Analysed message", "Messaggio analizzato")) {
            Text(a.text, color = C.muted, fontSize = 13.sp, maxLines = 8, overflow = TextOverflow.Ellipsis)
        }

        VSpace(16)
        if (a.verdict != Verdict.SAFE) {
            OutlinedButton(onClick = { showReport = true }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Filled.Campaign, null, tint = C.cyan)
                Spacer(Modifier.width(8.dp))
                Text(tr("Who to report it to", "A chi segnalarlo"), color = C.text)
            }
            VSpace(8)
        }
        Button(
            onClick = onShare, modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = C.cyan, contentColor = C.bg),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(Icons.Filled.Share, null)
            Spacer(Modifier.width(8.dp))
            Text(tr("Share the result", "Condividi il risultato"), fontWeight = FontWeight.Bold)
        }
        VSpace(8)
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Filled.Refresh, null, tint = C.cyan)
            Spacer(Modifier.width(8.dp))
            Text(tr("New analysis", "Nuova analisi"), color = C.text)
        }
        Copyright()
    }
}

@Composable
private fun ReportDialog(channels: List<String>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.card,
        icon = { Icon(Icons.Filled.Campaign, null, tint = C.cyan) },
        title = { Text(tr("Who to report it to", "A chi segnalarlo"), color = C.text, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    tr("ScamRadar doesn't report anything for you: use your own judgement on whether and to whom to report it.", "ScamRadar non segnala niente al posto tuo: valuta tu, con buon senso, se e a chi segnalarlo."),
                    color = C.text, fontSize = 15.sp, lineHeight = 21.sp,
                )
                channels.forEach { Bullet(C.cyan, null, it) }
                Text(
                    tr("Type the addresses yourself and use only official apps and sites, never the links or numbers in the message.", "Scrivi tu gli indirizzi e usa solo app e siti ufficiali, mai i link o i numeri del messaggio."),
                    color = C.muted, fontSize = 13.sp, lineHeight = 18.sp,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Got it", "Ho capito"), color = C.cyan, fontWeight = FontWeight.Bold) } },
    )
}

@Composable
private fun LinkCard(r: LinkReport, onlineEnabled: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(C.bg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val worst = r.findings.maxByOrNull { it.severity.ordinal }?.severity
        val dot = when {
            r.official != null && (worst == null || worst <= Severity.INFO || worst == Severity.GOOD) -> C.green
            worst == null -> C.muted
            else -> severityColor(worst)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Link, null, tint = dot, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(r.host, color = C.text, fontFamily = FontFamily.Monospace, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        r.finalHost?.let { Line(tr("Leads to", "Porta a"), it) }
        r.official?.let { Line(tr("Official site", "Sito ufficiale"), it) }
        r.ageDays?.let { Line(tr("Site age", "Età del sito"), if (it < 365) tr("$it days", "$it giorni") else tr("${it / 365} years", "${it / 365} anni")) }
        when {
            r.onlineChecked -> Line(tr("Dangerous-site lists", "Liste siti pericolosi"), if (r.listed) tr("REPORTED", "SEGNALATO") else tr("not listed", "non presente"))
            !onlineEnabled -> Line(tr("Online checks", "Controlli online"), "disattivati")
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row {
        Text("$label: ", color = C.muted, fontSize = 13.sp)
        Text(value, color = C.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
