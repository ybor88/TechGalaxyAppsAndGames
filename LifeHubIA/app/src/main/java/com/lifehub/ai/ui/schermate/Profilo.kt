// LifeHub AI — Profilo: nome, notifiche, riepilogo del mattino, dati di esempio, privacy. © Roberto Di Flumeri
package com.lifehub.ai.ui.schermate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifehub.ai.BuildConfig
import com.lifehub.ai.dominio.Formati
import com.lifehub.ai.ui.AppViewModel
import com.lifehub.ai.ui.C
import com.lifehub.ai.ui.componenti.*
import com.lifehub.ai.i18n.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfiloSchermata(vm: AppViewModel, chiediNotifiche: () -> Unit) {
    val nome by vm.nome.collectAsState()
    val notifiche by vm.notifiche.collectAsState()
    val riepilogo by vm.riepilogoMattino.collectAsState()
    val ora by vm.oraRiepilogo.collectAsState()
    val s by vm.istantanea.collectAsState()
    var modNome by remember { mutableStateOf(false) }
    var conferma by remember { mutableStateOf<String?>(null) }
    var sceltaOra by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BarraTitolo(tr("Profile", "Profilo"))
        Column(Modifier.padding(horizontal = 16.dp)) {
            com.lifehub.ai.i18n.LanguageSwitch(accent = C.Viola, onAccent = androidx.compose.ui.graphics.Color.White, textColor = C.Testo)
            Spacer(Modifier.height(12.dp))
            Scheda(brush = C.GradienteCard, bordo = C.Bordo2, onClick = { modNome = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(60.dp).clip(CircleShape).background(C.Gradiente), contentAlignment = Alignment.Center) {
                        Text(nome.take(1).uppercase().ifBlank { "?" }, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(nome.ifBlank { tr("No name", "Senza nome") }, style = MaterialTheme.typography.titleLarge)
                        Text(tr("${s.impegni.size} events · ${s.attivita.size} tasks · ${s.documenti.size} documents", "${s.impegni.size} impegni · ${s.attivita.size} attività · ${s.documenti.size} documenti"), fontSize = 12.sp, color = C.Tenue)
                    }
                    Icon(Icons.Filled.Edit, tr("Edit name", "Modifica nome"), tint = C.Tenue)
                }
            }

            Sezione(tr("Notifications", "Notifiche"), Icons.Filled.Notifications)
            Scheda(padding = 12) {
                Interruttore(tr("Event reminders", "Promemoria degli impegni"), tr("Alert before every event, including recurring ones", "Avviso prima di ogni impegno, anche ricorrente"), notifiche) { vm.impostaNotifiche(it); if (it) chiediNotifiche() }
                Interruttore(tr("Morning summary", "Riepilogo del mattino"), tr("Events, tasks and documents about to expire", "Impegni, attività e documenti in scadenza"), riepilogo && notifiche) { vm.impostaRiepilogo(it); if (it) { vm.impostaNotifiche(true); chiediNotifiche() } }
                if (riepilogo && notifiche) {
                    TextButton({ sceltaOra = true }) { Icon(Icons.Filled.Schedule, null, tint = C.Ciano); Spacer(Modifier.width(8.dp)); Text(tr("Every day at ${Formati.ora(ora)}", "Ogni giorno alle ${Formati.ora(ora)}"), color = C.Ciano) }
                }
            }

            Sezione(tr("Data", "Dati"), Icons.Filled.Storage)
            Scheda(padding = 6) {
                Voce(Icons.Filled.Science, tr("Load sample data", "Carica dati di esempio"), tr("Replaces current data with sample data", "Sostituisce i dati attuali con dati fittizi"), C.Viola) { conferma = "esempi" }
                Voce(Icons.Filled.DeleteForever, tr("Delete all data", "Cancella tutti i dati"), tr("Events, finances, documents, health and chat", "Impegni, finanze, documenti, salute e chat"), C.Rosso) { conferma = "cancella" }
            }

            Sezione("Privacy", Icons.Filled.Lock)
            Scheda {
                Text(tr("Everything stays on your phone. LifeHub AI has no account, doesn't use the Internet and doesn't send your data to anyone: ", "Tutto resta sul tuo telefono. LifeHub AI non ha account, non usa Internet e non invia i tuoi dati a nessuno: ") +
                    tr("the app doesn't even have network permission.", "l'app non ha nemmeno il permesso di accesso alla rete."), fontSize = 14.sp, lineHeight = 20.sp)
                Spacer(Modifier.height(8.dp))
                Text(tr("The assistant is a language understanding engine that runs on the device: it recognises sentences in Italian and English ", "L'assistente è un motore di comprensione del linguaggio che gira sul dispositivo: riconosce frasi in italiano ") +
                    tr("(events, expenses, questions about your data) and works out tips from your spending habits and deadlines.", "(impegni, spese, domande sui tuoi dati) e calcola consigli dalle tue abitudini di spesa e dalle scadenze."), fontSize = 13.sp, color = C.Tenue, lineHeight = 19.sp)
            }
            Spacer(Modifier.height(18.dp))
            Text("LifeHub AI ${BuildConfig.VERSION_NAME}", color = C.Tenue, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text("© Roberto Di Flumeri", color = C.Tenue, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(24.dp))
        }
    }

    if (modNome) {
        var t by remember { mutableStateOf(nome) }
        Modulo(tr("Your name", "Il tuo nome"), salvabile = t.isNotBlank(), onChiudi = { modNome = false }, onSalva = { vm.impostaNome(t); modNome = false }) {
            Campo(t, { t = it.take(30) }, tr("Name", "Nome"))
        }
    }
    if (sceltaOra) {
        val stato = rememberTimePickerState(ora / 60, ora % 60, true)
        AlertDialog(onDismissRequest = { sceltaOra = false }, containerColor = C.Card, text = { TimePicker(stato) },
            confirmButton = { TextButton({ vm.impostaOraRiepilogo(stato.hour * 60 + stato.minute); sceltaOra = false }) { Text("OK") } },
            dismissButton = { TextButton({ sceltaOra = false }) { Text(tr("Cancel", "Annulla")) } })
    }
    conferma?.let { c ->
        AlertDialog(
            onDismissRequest = { conferma = null }, containerColor = C.Card,
            title = { Text(if (c == "esempi") tr("Load the sample data?", "Caricare i dati di esempio?") else tr("Delete everything?", "Cancellare tutto?")) },
            text = { Text(if (c == "esempi") tr("Current data will be replaced with sample data to try the app.", "I dati attuali verranno sostituiti con dati fittizi per provare l'app.") else tr("All data will be permanently deleted from this phone.", "Tutti i dati verranno eliminati definitivamente da questo telefono.")) },
            confirmButton = { TextButton({ if (c == "esempi") vm.caricaEsempi() else vm.cancellaTutto(); conferma = null }) { Text(tr("Confirm", "Conferma"), color = C.Rosso) } },
            dismissButton = { TextButton({ conferma = null }) { Text(tr("Cancel", "Annulla")) } },
        )
    }
}

@Composable
private fun Voce(icona: androidx.compose.ui.graphics.vector.ImageVector, titolo: String, sotto: String, colore: Color, onClick: () -> Unit) {
    TextButton(onClick, Modifier.fillMaxWidth()) {
        IconaTonda(icona, colore, 36)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(titolo, color = C.Testo, fontWeight = FontWeight.Medium); Text(sotto, fontSize = 12.sp, color = C.Tenue) }
        Icon(Icons.Filled.ChevronRight, null, tint = C.Tenue)
    }
}
