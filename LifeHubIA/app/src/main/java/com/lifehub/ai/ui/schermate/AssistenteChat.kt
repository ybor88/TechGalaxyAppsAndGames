// LifeHub AI — Assistente: chat in italiano che crea impegni, attività e spese e risponde sui tuoi dati. © Roberto Di Flumeri
package com.lifehub.ai.ui.schermate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifehub.ai.dominio.Assistente
import com.lifehub.ai.ui.AppViewModel
import com.lifehub.ai.ui.C
import com.lifehub.ai.ui.componenti.BarraTitolo
import com.lifehub.ai.i18n.tr

@Composable
fun AssistenteSchermata(vm: AppViewModel) {
    val messaggi by vm.messaggi.collectAsState()
    val scrive by vm.staScrivendo.collectAsState()
    val nome by vm.nome.collectAsState()
    var testo by remember { mutableStateOf("") }
    var conferma by remember { mutableStateOf(false) }
    val lista = rememberLazyListState()
    LaunchedEffect(messaggi.size, scrive) { if (messaggi.isNotEmpty()) lista.animateScrollToItem(messaggi.size + if (scrive) 1 else 0) }
    val invia = { vm.chiedi(testo); testo = "" }

    Column(Modifier.fillMaxSize().imePadding()) {
        BarraTitolo(tr("AI Assistant", "Assistente IA"), tr("Runs on your phone, even offline", "Funziona sul telefono, anche offline")) {
            if (messaggi.isNotEmpty()) IconButton({ conferma = true }) { Icon(Icons.Filled.DeleteSweep, tr("Clear chat", "Svuota chat"), tint = C.Tenue) }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = lista, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Fumetto(false, tr("Hi${if (nome.isNotBlank()) " $nome" else ""}! I\'m your assistant. Write to me as you would to a person: ", "Ciao${if (nome.isNotBlank()) " $nome" else ""}! Sono il tuo assistente. Scrivimi come parleresti a una persona: ") +
                    tr("I can add events, tasks and expenses, tell you what's on your agenda, how much you've spent and what's about to expire. Type \"help\" for the full list.", "posso aggiungere impegni, attività e spese, dirti cosa hai in agenda, quanto hai speso e cosa sta per scadere. Scrivi \"aiuto\" per l'elenco completo."))
            }
            items(messaggi, key = { it.id }) { m -> Fumetto(m.dallUtente, m.testo) }
            if (scrive) item { Fumetto(false, "…") }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Assistente.esempi.forEach { e ->
                Text(e, fontSize = 13.sp, color = C.Testo, modifier = Modifier.clip(CircleShape).border(1.dp, C.Bordo2, CircleShape).clickable { vm.chiedi(e) }.padding(horizontal = 12.dp, vertical = 7.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                testo, { nuovo -> if (nuovo.contains('\n')) { testo = nuovo.replace('\n', ' ').trim(); invia() } else testo = nuovo.take(300) }, Modifier.weight(1f), placeholder = { Text(tr("Write a message…", "Scrivi un messaggio…"), color = C.Tenue) },
                shape = RoundedCornerShape(24.dp), maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { invia() }),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.Ciano, unfocusedBorderColor = C.Bordo2, unfocusedContainerColor = C.Card, focusedContainerColor = C.Card),
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(50.dp).clip(CircleShape).background(if (testo.isBlank()) androidx.compose.ui.graphics.Brush.linearGradient(listOf(C.Card2, C.Card2)) else C.Gradiente)
                .clickable(enabled = testo.isNotBlank() && !scrive) { invia() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Send, tr("Send", "Invia"), tint = if (testo.isBlank()) C.Tenue else Color.White)
            }
        }
    }
    if (conferma) AlertDialog(
        onDismissRequest = { conferma = false }, containerColor = C.Card,
        title = { Text(tr("Clear the chat?", "Svuotare la chat?")) }, text = { Text(tr("Messages are deleted; the events, tasks and expenses created are kept.", "I messaggi vengono cancellati; impegni, attività e spese creati restano.")) },
        confirmButton = { TextButton({ vm.svuotaChat(); conferma = false }) { Text(tr("Clear", "Svuota"), color = C.Rosso) } },
        dismissButton = { TextButton({ conferma = false }) { Text(tr("Cancel", "Annulla")) } },
    )
}

@Composable
private fun Fumetto(utente: Boolean, testo: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (utente) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom) {
        if (!utente) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(C.Gradiente), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
        }
        val forma = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (utente) 18.dp else 4.dp, bottomEnd = if (utente) 4.dp else 18.dp)
        Text(
            testo, fontSize = 15.sp, lineHeight = 21.sp, color = if (utente) Color.White else C.Testo, textAlign = TextAlign.Start,
            modifier = Modifier.widthIn(max = 290.dp).clip(forma)
                .then(if (utente) Modifier.background(C.GradienteOrizz) else Modifier.background(C.Card).border(1.dp, C.Bordo, forma))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}
