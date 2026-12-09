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
        BarraTitolo("Profilo")
        Column(Modifier.padding(horizontal = 16.dp)) {
            Scheda(brush = C.GradienteCard, bordo = C.Bordo2, onClick = { modNome = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(60.dp).clip(CircleShape).background(C.Gradiente), contentAlignment = Alignment.Center) {
                        Text(nome.take(1).uppercase().ifBlank { "?" }, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(nome.ifBlank { "Senza nome" }, style = MaterialTheme.typography.titleLarge)
                        Text("${s.impegni.size} impegni · ${s.attivita.size} attività · ${s.documenti.size} documenti", fontSize = 12.sp, color = C.Tenue)
                    }
                    Icon(Icons.Filled.Edit, "Modifica nome", tint = C.Tenue)
                }
            }

            Sezione("Notifiche", Icons.Filled.Notifications)
            Scheda(padding = 12) {
                Interruttore("Promemoria degli impegni", "Avviso prima di ogni impegno, anche ricorrente", notifiche) { vm.impostaNotifiche(it); if (it) chiediNotifiche() }
                Interruttore("Riepilogo del mattino", "Impegni, attività e documenti in scadenza", riepilogo && notifiche) { vm.impostaRiepilogo(it); if (it) { vm.impostaNotifiche(true); chiediNotifiche() } }
                if (riepilogo && notifiche) {
                    TextButton({ sceltaOra = true }) { Icon(Icons.Filled.Schedule, null, tint = C.Ciano); Spacer(Modifier.width(8.dp)); Text("Ogni giorno alle ${Formati.ora(ora)}", color = C.Ciano) }
                }
            }

            Sezione("Dati", Icons.Filled.Storage)
            Scheda(padding = 6) {
                Voce(Icons.Filled.Science, "Carica dati di esempio", "Sostituisce i dati attuali con dati fittizi", C.Viola) { conferma = "esempi" }
                Voce(Icons.Filled.DeleteForever, "Cancella tutti i dati", "Impegni, finanze, documenti, salute e chat", C.Rosso) { conferma = "cancella" }
            }

            Sezione("Privacy", Icons.Filled.Lock)
            Scheda {
                Text("Tutto resta sul tuo telefono. LifeHub AI non ha account, non usa Internet e non invia i tuoi dati a nessuno: " +
                    "l'app non ha nemmeno il permesso di accesso alla rete.", fontSize = 14.sp, lineHeight = 20.sp)
                Spacer(Modifier.height(8.dp))
                Text("L'assistente è un motore di comprensione del linguaggio che gira sul dispositivo: riconosce frasi in italiano " +
                    "(impegni, spese, domande sui tuoi dati) e calcola consigli dalle tue abitudini di spesa e dalle scadenze.", fontSize = 13.sp, color = C.Tenue, lineHeight = 19.sp)
            }
            Spacer(Modifier.height(18.dp))
            Text("LifeHub AI ${BuildConfig.VERSION_NAME}", color = C.Tenue, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text("© Roberto Di Flumeri", color = C.Tenue, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(24.dp))
        }
    }

    if (modNome) {
        var t by remember { mutableStateOf(nome) }
        Modulo("Il tuo nome", salvabile = t.isNotBlank(), onChiudi = { modNome = false }, onSalva = { vm.impostaNome(t); modNome = false }) {
            Campo(t, { t = it.take(30) }, "Nome")
        }
    }
    if (sceltaOra) {
        val stato = rememberTimePickerState(ora / 60, ora % 60, true)
        AlertDialog(onDismissRequest = { sceltaOra = false }, containerColor = C.Card, text = { TimePicker(stato) },
            confirmButton = { TextButton({ vm.impostaOraRiepilogo(stato.hour * 60 + stato.minute); sceltaOra = false }) { Text("OK") } },
            dismissButton = { TextButton({ sceltaOra = false }) { Text("Annulla") } })
    }
    conferma?.let { c ->
        AlertDialog(
            onDismissRequest = { conferma = null }, containerColor = C.Card,
            title = { Text(if (c == "esempi") "Caricare i dati di esempio?" else "Cancellare tutto?") },
            text = { Text(if (c == "esempi") "I dati attuali verranno sostituiti con dati fittizi per provare l'app." else "Tutti i dati verranno eliminati definitivamente da questo telefono.") },
            confirmButton = { TextButton({ if (c == "esempi") vm.caricaEsempi() else vm.cancellaTutto(); conferma = null }) { Text("Conferma", color = C.Rosso) } },
            dismissButton = { TextButton({ conferma = null }) { Text("Annulla") } },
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
