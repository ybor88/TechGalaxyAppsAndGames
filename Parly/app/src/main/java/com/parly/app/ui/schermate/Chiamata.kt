// Parly — la chiamata a voce con il robot. © Roberto Di Flumeri
package com.parly.app.ui.schermate

import com.parly.app.i18n.tr
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.parly.app.R
import com.parly.app.dominio.Abitudine
import com.parly.app.dominio.Turno
import com.parly.app.ui.Colori
import com.parly.app.ui.ParlyViewModel
import com.parly.app.ui.StatoChiamata
import com.parly.app.ui.UiStato

private val SfondoChiamata = Brush.verticalGradient(listOf(Color(0xFF0A1A3F), Color(0xFF0E2C6E), Color(0xFF123A8C)))

@Composable
fun SchermataChiamata(stato: UiStato, vm: ParlyViewModel) {
    val c = stato.chiamata
    val context = LocalContext.current
    var tastiera by remember { mutableStateOf(false) }
    var testo by remember { mutableStateOf("") }
    var permessoNegato by remember { mutableStateOf(false) }

    val richiestaMicrofono = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        permessoNegato = !ok
        if (ok) vm.ascolta() else { vm.ascoltoAutomatico(false); tastiera = true }
    }
    val richiestaNotifiche = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val haMicrofono = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    // icone della barra di stato chiare sullo sfondo scuro della chiamata
    val vista = LocalView.current
    DisposableEffect(Unit) {
        val finestra = (vista.context as? Activity)?.window
        val controllo = finestra?.let { WindowCompat.getInsetsController(it, vista) }
        controllo?.isAppearanceLightStatusBars = false
        controllo?.isAppearanceLightNavigationBars = false
        onDispose {
            controllo?.isAppearanceLightStatusBars = true
            controllo?.isAppearanceLightNavigationBars = true
        }
    }

    LaunchedEffect(Unit) {
        if (!haMicrofono) richiestaMicrofono.launch(Manifest.permission.RECORD_AUDIO)
        else if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) richiestaNotifiche.launch(Manifest.permission.POST_NOTIFICATIONS)
        if (!vm.riconoscimentoDisponibile) { vm.ascoltoAutomatico(false); tastiera = true }
    }

    fun premiMicrofono() {
        if (!vm.riconoscimentoDisponibile) { tastiera = true; return }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            richiestaMicrofono.launch(Manifest.permission.RECORD_AUDIO)
        } else vm.microfono()
    }

    Column(Modifier.fillMaxSize().background(SfondoChiamata).safeDrawingPadding()) {
        // intestazione
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${c.scenario.emoji}  ${c.scenario.titolo}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    tr("Level ${stato.impostazioni.livello.codice}", "Livello ${stato.impostazioni.livello.codice}") + (if (c.lento) tr(" · slow voice", " · voce lenta") else ""),
                    color = Color(0xAAFFFFFF), fontSize = 13.sp,
                )
            }
            Text(
                Abitudine.formatoMinuti(c.secondi), color = Color.White, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0x33FFFFFF)).padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        // robot: grande all'inizio, poi si rimpicciolisce per lasciare spazio alla conversazione
        val dimensioneRobot by animateDpAsState(if (c.turni.isEmpty()) 200.dp else 96.dp, tween(450), label = "robot")
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Robot(c.stato, dimensioneRobot)
        }
        Text(
            when (c.stato) {
                StatoChiamata.PARLA -> tr("Parly is speaking…", "Parly sta parlando…")
                StatoChiamata.ASCOLTA -> tr("I'm listening… speak English", "Ti ascolto… parla in inglese")
                StatoChiamata.PENSA -> tr("Parly is thinking…", "Parly sta pensando…")
                StatoChiamata.INATTIVO -> if (vm.riconoscimentoDisponibile) tr("Tap the microphone to answer", "Tocca il microfono per rispondere") else tr("Type your answer below", "Scrivi la tua risposta qui sotto")
            },
            color = if (c.stato == StatoChiamata.ASCOLTA) Colori.Arancio else Color(0xCCFFFFFF),
            fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )

        // trascrizione
        val lista = rememberLazyListState()
        val righe = c.turni + listOfNotNull(
            c.rispostaInCorso.takeIf { it.isNotBlank() && c.stato != StatoChiamata.INATTIVO }?.let { Turno(false, it) },
            c.parziale.takeIf { it.isNotBlank() }?.let { Turno(true, "$it…") },
        )
        LaunchedEffect(righe.size, c.rispostaInCorso, c.parziale) { if (righe.isNotEmpty()) lista.animateScrollToItem(righe.lastIndex) }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            state = lista, verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(righe) { t -> Fumetto(t) { vm.riascolta(t.testo) } }
            if (c.stato == StatoChiamata.PENSA && c.rispostaInCorso.isBlank()) {
                item { Text("…", color = Color.White, fontSize = 26.sp, modifier = Modifier.padding(start = 12.dp)) }
            }
        }

        c.errore?.let {
            Text(
                it, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 2,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).clip(RoundedCornerShape(12.dp))
                    .background(Color(0x66E5484D)).padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        if (permessoNegato) {
            Text(tr("Without a microphone you can type your answers with the keyboard.", "Senza microfono puoi scrivere le risposte con la tastiera."), color = Color(0xCCFFFFFF), fontSize = 13.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(4.dp))
        }

        if (tastiera) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    testo, { testo = it }, Modifier.weight(1f), placeholder = { Text(tr("Write in English…", "Scrivi in inglese…"), color = Color(0x99FFFFFF)) },
                    shape = RoundedCornerShape(18.dp), maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Colori.Arancio, unfocusedBorderColor = Color(0x55FFFFFF), cursorColor = Colori.Arancio,
                    ),
                )
                IconButton(
                    onClick = { vm.invia(testo); testo = "" }, enabled = testo.isNotBlank() && c.stato != StatoChiamata.PENSA,
                ) { Icon(Icons.AutoMirrored.Rounded.Send, tr("Send", "Invia"), tint = Colori.Arancio) }
            }
        }

        // comandi
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            ComandoPiccolo("🐢", tr("I didn't get it", "Non ho capito"), abilitato = c.stato != StatoChiamata.PENSA) { vm.nonHoCapito() }
            BottoneMicrofono(c.stato, c.volume) { premiMicrofono() }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(58.dp).clip(CircleShape).background(Colori.Rosso).clickable { vm.termina() },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.CallEnd, tr("Hang up", "Riaggancia"), tint = Color.White, modifier = Modifier.size(30.dp)) }
                Text(tr("End", "Fine"), color = Color(0xCCFFFFFF), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Switch(
                c.ascoltoAutomatico, { vm.ascoltoAutomatico(it) },
                colors = SwitchDefaults.colors(checkedTrackColor = Colori.Arancio, checkedThumbColor = Color.White),
                modifier = Modifier.scale(0.8f),
            )
            Text(tr("Hands-free", "Mani libere"), color = Color(0xCCFFFFFF), fontSize = 13.sp, modifier = Modifier.weight(1f))
            if (c.lento) {
                Text(tr("Normal speed", "Velocità normale"), color = Colori.Arancio, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { vm.velocitaNormale() }.padding(8.dp))
            }
            IconButton(onClick = { tastiera = !tastiera }) {
                Icon(Icons.Rounded.Keyboard, tr("Keyboard", "Tastiera"), tint = if (tastiera) Colori.Arancio else Color(0xCCFFFFFF))
            }
        }
    }
}

@Composable
private fun Robot(stato: StatoChiamata, dimensione: Dp = 200.dp) {
    val animazione = rememberInfiniteTransition(label = "robot")
    val pulsazione by animazione.animateFloat(
        1f, 1.12f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "pulsazione",
    )
    val dondolio by animazione.animateFloat(
        -4f, 4f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "dondolio",
    )
    val parla = stato == StatoChiamata.PARLA
    val f = dimensione / 200.dp // proporzione rispetto alla misura piena
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(dimensione)) {
        Box(
            Modifier.size(178.dp * f).scale(if (parla) pulsazione else 1f).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0x664DA3FF), Color(0x0D4DA3FF)))),
        )
        Image(
            painterResource(R.drawable.parly_avatar), "Parly",
            Modifier.padding(top = ((if (parla || stato == StatoChiamata.PENSA) dondolio + 4f else 4f) * f).dp)
                .size(150.dp * f).clip(CircleShape).background(Color(0xFFE8F1FF)),
        )
    }
}

@Composable
private fun Fumetto(t: Turno, riascolta: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (t.utente) Arrangement.End else Arrangement.Start) {
        Row(
            Modifier.larghezzaMassima(0.95f)
                .clip(RoundedCornerShape(18.dp, 18.dp, if (t.utente) 4.dp else 18.dp, if (t.utente) 18.dp else 4.dp))
                .background(if (t.utente) Colori.Arancio else Color(0x26FFFFFF))
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t.testo, color = Color.White, fontSize = 16.sp, lineHeight = 22.sp, modifier = Modifier.weight(1f, fill = false))
            if (!t.utente) {
                Icon(
                    Icons.Rounded.VolumeUp, tr("Replay", "Riascolta"), tint = Color(0xAAFFFFFF),
                    modifier = Modifier.padding(start = 6.dp).size(20.dp).clickable(onClick = riascolta),
                )
            }
        }
    }
}

/** Larghezza massima del fumetto senza riempire tutta la riga. */
private fun Modifier.larghezzaMassima(frazione: Float): Modifier = this.layout { misurabile, vincoli ->
    val p = misurabile.measure(vincoli.copy(minWidth = 0, maxWidth = (vincoli.maxWidth * frazione).toInt()))
    layout(p.width, p.height) { p.place(0, 0) }
}

@Composable
private fun BottoneMicrofono(stato: StatoChiamata, volume: Float, onClick: () -> Unit) {
    val ascolta = stato == StatoChiamata.ASCOLTA
    val alone by animateFloatAsState(if (ascolta) 1f + volume * 0.35f else 1f, label = "alone")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
            Box(Modifier.size(86.dp).scale(alone).clip(CircleShape).background(if (ascolta) Color(0x55FF9F1C) else Color(0x22FFFFFF)))
            Box(
                Modifier.size(78.dp).clip(CircleShape).background(if (ascolta) Colori.Arancio else Colori.Blu).clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                when (stato) {
                    StatoChiamata.PENSA -> CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                    StatoChiamata.ASCOLTA -> Icon(Icons.Rounded.Stop, tr("I'm done", "Ho finito"), tint = Color.White, modifier = Modifier.size(38.dp))
                    else -> Icon(Icons.Rounded.Mic, tr("Talk", "Parla"), tint = Color.White, modifier = Modifier.size(38.dp))
                }
            }
        }
        Text(
            when (stato) { StatoChiamata.ASCOLTA -> tr("I'm done", "Ho finito"); StatoChiamata.PARLA -> tr("Interrupt and talk", "Interrompi e parla"); else -> tr("Talk", "Parla") },
            color = Color(0xCCFFFFFF), fontSize = 12.sp,
        )
    }
}

@Composable
private fun ComandoPiccolo(emoji: String, etichetta: String, abilitato: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp)) {
        Box(
            Modifier.size(58.dp).clip(CircleShape).background(Color(if (abilitato) 0x33FFFFFF else 0x14FFFFFF))
                .clickable(enabled = abilitato, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Text(emoji, fontSize = 24.sp) }
        Text(etichetta, color = Color(0xCCFFFFFF), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
    }
}
