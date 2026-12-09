// LifeHub AI — navigazione: barra inferiore, pila delle schermate e benvenuto. © Roberto Di Flumeri
package com.lifehub.ai.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifehub.ai.ui.componenti.*
import com.lifehub.ai.ui.schermate.*

enum class Schermata { HOME, AGENDA, ASSISTENTE, REPORT, PROFILO, ATTIVITA, FINANZE, DOCUMENTI, SALUTE, OBIETTIVI }

private val schede = listOf(Schermata.HOME, Schermata.AGENDA, Schermata.ASSISTENTE, Schermata.REPORT, Schermata.PROFILO)

@Composable
fun Radice(vm: AppViewModel, chiediNotifiche: () -> Unit) {
    val benvenuto by vm.benvenuto.collectAsState()
    Surface(Modifier.fillMaxSize(), color = C.Sfondo) {
        if (benvenuto) Benvenuto(vm, chiediNotifiche) else Principale(vm, chiediNotifiche)
    }
}

@Composable
private fun Principale(vm: AppViewModel, chiediNotifiche: () -> Unit) {
        LaunchedEffect(Unit) { chiediNotifiche() }

        var scheda by rememberSaveable { mutableStateOf(Schermata.HOME) }
        val pila = remember { mutableStateListOf<Schermata>() }
        val corrente = pila.lastOrNull() ?: scheda
        val vai: (Schermata) -> Unit = { s -> if (s in schede) { pila.clear(); scheda = s } else pila.add(s) }
        val indietro: () -> Unit = { if (pila.isNotEmpty()) pila.removeAt(pila.lastIndex) else scheda = Schermata.HOME }
        BackHandler(enabled = pila.isNotEmpty() || scheda != Schermata.HOME, onBack = indietro)

        Scaffold(
            containerColor = C.Sfondo,
            bottomBar = { BarraInferiore(if (pila.isEmpty()) scheda else null, vai) },
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad).statusBarsPadding()) {
                AnimatedContent(corrente, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "schermata") { s ->
                    val su: (() -> Unit)? = if (pila.isNotEmpty()) indietro else null
                    when (s) {
                        Schermata.HOME -> HomeSchermata(vm, vai)
                        Schermata.AGENDA -> AgendaSchermata(vm, su)
                        Schermata.ASSISTENTE -> AssistenteSchermata(vm)
                        Schermata.REPORT -> ReportSchermata(vm)
                        Schermata.PROFILO -> ProfiloSchermata(vm, chiediNotifiche)
                        Schermata.ATTIVITA -> AttivitaSchermata(vm, indietro)
                        Schermata.FINANZE -> FinanzeSchermata(vm, indietro)
                        Schermata.DOCUMENTI -> DocumentiSchermata(vm, indietro)
                        Schermata.SALUTE -> SaluteSchermata(vm, indietro)
                        Schermata.OBIETTIVI -> ObiettiviSchermata(vm, indietro)
                    }
                }
            }
        }
}

@Composable
private fun BarraInferiore(attiva: Schermata?, vai: (Schermata) -> Unit) {
    Column(Modifier.background(C.Sfondo2)) {
        HorizontalDivider(color = C.Bordo)
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(68.dp), verticalAlignment = Alignment.CenterVertically) {
            VoceBarra("Home", Icons.Outlined.Home, Icons.Filled.Home, attiva == Schermata.HOME) { vai(Schermata.HOME) }
            VoceBarra("Agenda", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth, attiva == Schermata.AGENDA) { vai(Schermata.AGENDA) }
            Column(Modifier.weight(1f).clickable { vai(Schermata.ASSISTENTE) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(C.Gradiente)
                    .then(if (attiva == Schermata.ASSISTENTE) Modifier.border(2.dp, Color.White, CircleShape) else Modifier), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Text("Assistente IA", fontSize = 10.sp, color = if (attiva == Schermata.ASSISTENTE) Color.White else C.Tenue, maxLines = 1)
            }
            VoceBarra("Report", Icons.Outlined.BarChart, Icons.Filled.BarChart, attiva == Schermata.REPORT) { vai(Schermata.REPORT) }
            VoceBarra("Profilo", Icons.Outlined.Person, Icons.Filled.Person, attiva == Schermata.PROFILO) { vai(Schermata.PROFILO) }
        }
    }
}

@Composable
private fun RowScope.VoceBarra(testo: String, icona: ImageVector, iconaOn: ImageVector, on: Boolean, onClick: () -> Unit) {
    Column(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(if (on) iconaOn else icona, testo, tint = if (on) C.Ciano else C.Tenue, modifier = Modifier.size(25.dp))
        Spacer(Modifier.height(3.dp))
        Text(testo, fontSize = 11.sp, color = if (on) C.Ciano else C.Tenue, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun Benvenuto(vm: AppViewModel, chiediNotifiche: () -> Unit) {
    var nome by remember { mutableStateOf(vm.nome.value) }
    var esempi by remember { mutableStateOf(true) }
    Column(
        Modifier.fillMaxSize().background(C.Sfondo).verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().imePadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(30.dp))
        Box(Modifier.size(96.dp).clip(RoundedCornerShape(28.dp)).background(C.Gradiente), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(52.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text("LifeHub AI", style = MaterialTheme.typography.headlineMedium)
        Text("La tua vita, organizzata in un unico posto", color = C.Tenue, textAlign = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        Campo(nome, { nome = it.take(30) }, "Come ti chiami?")
        Interruttore("Carica dati di esempio", "Per provare subito l'app; puoi cancellarli dal Profilo", esempi) { esempi = it }
        Spacer(Modifier.height(16.dp))
        BottoneGradiente("Inizia", Icons.Filled.ArrowForward, Modifier.fillMaxWidth(), abilitato = nome.isNotBlank()) {
            vm.completaBenvenuto(nome, esempi)
        }
        Spacer(Modifier.height(26.dp))
        listOf(
            Triple(Icons.Filled.CalendarMonth, "Agenda intelligente", "Impegni, ricorrenze e promemoria") to C.Blu,
            Triple(Icons.Filled.AccountBalanceWallet, "Finanze personali", "Entrate, uscite e budget mensili") to C.Verde,
            Triple(Icons.Filled.Description, "Documenti e scadenze", "CIE, SPID, bollette, assicurazioni, revisioni") to C.Arancio,
            Triple(Icons.Filled.Favorite, "Salute e obiettivi", "Abitudini, allenamenti e traguardi") to C.Rosa,
            Triple(Icons.Filled.AutoAwesome, "Assistente IA", "Scrivi come parli: \"riunione domani alle 10\"") to C.Viola,
        ).forEach { (t, col) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconaTonda(t.first, col)
                Spacer(Modifier.width(14.dp))
                Column { Text(t.second, fontWeight = FontWeight.SemiBold); Text(t.third, fontSize = 13.sp, color = C.Tenue) }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Tutti i dati restano sul tuo telefono: niente account, niente cloud.", fontSize = 12.sp, color = C.Tenue, textAlign = TextAlign.Center)
        Text("© Roberto Di Flumeri", fontSize = 12.sp, color = C.Tenue, modifier = Modifier.padding(top = 6.dp))
    }
}
