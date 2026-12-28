package com.matchmind.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.matchmind.app.R
import com.matchmind.app.dati.Preferenze
import com.matchmind.app.dati.Repository
import com.matchmind.app.dominio.Contabilita
import com.matchmind.app.dominio.Leghe
import com.matchmind.app.dominio.Mercato
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.matchmind.app.dominio.Sport
import com.matchmind.app.dominio.Generatore as G
import kotlin.math.roundToInt
import com.matchmind.app.i18n.tr

// Impostazioni, gestione del credito virtuale e dialoghi. © Roberto Di Flumeri

/** Accetta "1.000,50", "1000.5", "€ 20". */
fun leggiImporto(testo: String): Double? {
    var t = testo.replace("€", "").replace(" ", "").trim()
    // "1.000" con il punto delle migliaia vale mille, non uno
    if (t.contains(',') || Regex("""^\d{1,3}(\.\d{3})+$""").matches(t)) t = t.replace(".", "").replace(',', '.')
    if (!Regex("""^\d*\.?\d+$""").matches(t)) return null
    return t.toDoubleOrNull()?.takeIf { it > 0 && it < 100_000_000 }
}

@Composable
internal fun CampoImporto(valore: String, onCambia: (String) -> Unit, etichetta: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = valore, onValueChange = onCambia, label = { Text(etichetta) }, singleLine = true, prefix = { Text("€ ") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        isError = valore.isNotBlank() && leggiImporto(valore) == null,
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Colori.Verde, focusedLabelColor = Colori.Verde, cursorColor = Colori.Verde),
        modifier = modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SchermataImpostazioni(vm: MatchMindViewModel) {
    val pref by vm.preferenze.collectAsState()
    val movimenti by vm.movimenti.collectAsState()
    val p = pref ?: Preferenze()
    val saldo = Contabilita.saldo(movimenti)
    var ricarica by remember { mutableStateOf(false) }
    var azzera by remember { mutableStateOf(false) }
    var cancella by remember { mutableStateOf(false) }
    var puntata by remember(p.puntata) { mutableStateOf(p.puntata.toString().removeSuffix(".0").replace('.', ',')) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text(tr("Settings", "Impostazioni"), style = MaterialTheme.typography.headlineSmall) }
        item { com.matchmind.app.i18n.LanguageSwitch(accent = Colori.Verde, onAccent = Colori.Sfondo, textColor = Colori.Testo) }
        item {
            Scheda {
                Etichetta(tr("Virtual credit", "Credito virtuale"))
                Text(saldo.euro(), style = MaterialTheme.typography.headlineSmall, color = if (saldo >= 0) Colori.Testo else Colori.Rosso)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { ricarica = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Colori.Verde, contentColor = Colori.Sfondo)) { Text(tr("Top up", "Ricarica")) }
                    OutlinedButton(onClick = { azzera = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Text(tr("Reset credit", "Azzera credito"), color = Colori.Arancio)
                    }
                }
                Text(tr("Reset brings the balance to zero (even if in debt); then you can top up new credit. Betslip history and the method's result are kept.", "Azzera porta il saldo a zero (anche se in debito); poi puoi ricaricare un nuovo credito. Lo storico delle schedine e il risultato del metodo restano."),
                    style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
            }
        }
        item {
            Scheda {
                Etichetta(tr("Betslip", "Bolletta"))
                CampoImporto(puntata, { puntata = it }, tr("Default stake", "Puntata predefinita"))
                Text(tr("Pick types (football)", "Tipi di pronostico (calcio)"), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Mercato.entries.forEach { m ->
                        val attivo = m == Mercato.VINCENTE || m in p.mercati
                        FilterChip(
                            selected = attivo,
                            enabled = m != Mercato.VINCENTE,
                            onClick = { vm.salva(p.copy(mercati = if (m in p.mercati) p.mercati - m else p.mercati + m)) },
                            label = { Text(m.etichetta) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Colori.Verde.copy(alpha = 0.2f), selectedLabelColor = Colori.Verde,
                                disabledSelectedContainerColor = Colori.Verde.copy(alpha = 0.12f), disabledLabelColor = Colori.Verde.copy(alpha = 0.7f)),
                        )
                    }
                }
                Text(tr("Winner is always on. For each match MatchMind picks the most reliable bet among the enabled types. Basketball: winner only.", "Vincente sempre attivo. Per ogni partita MatchMind sceglie la giocata più affidabile tra i tipi attivi. Nel basket solo vincente."),
                    style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
                Button(
                    onClick = {
                        val importo = leggiImporto(puntata)
                        if (importo == null) vm.mostra(tr("Invalid stake", "Puntata non valida"))
                        else { vm.salva(p.copy(puntata = importo)); vm.mostra(tr("Settings saved", "Impostazioni salvate")) }
                    },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Colori.Verde, contentColor = Colori.Sfondo),
                ) { Text(tr("Save", "Salva")) }
            }
        }
        item { SchedaBackup(vm) }
        item {
            Scheda {
                Etichetta(tr("Data sources", "Fonti dei dati"))
                Text(tr("Matches, real results and standings: ESPN public feed. Odds: DraftKings (reported by ESPN). If a match has no odds, they are estimated from the probability and marked as \"estimated\".", "Partite, risultati reali e classifiche: feed pubblico ESPN. Quote: DraftKings (riportate da ESPN). Se una partita non è quotata la quota viene stimata dalla probabilità e indicata come \"stimata\"."),
                    style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
                Text(tr("Football: ${Leghe.CALCIO.joinToString { it.nome }}", "Calcio: ${Leghe.CALCIO.joinToString { it.nome }}"), style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
                Text(tr("Basketball: ${Leghe.BASKET.joinToString { it.nome }}", "Basket: ${Leghe.BASKET.joinToString { it.nome }}"), style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
            }
        }
        item {
            Scheda(bordo = Colori.Arancio.copy(alpha = 0.5f)) {
                Etichetta(tr("Responsible gaming", "Gioco responsabile"), Colori.Arancio)
                Text(tr("MatchMind is a simulation with virtual credit: no real bets, no payments. No method can guarantee wins. ", "MatchMind è una simulazione con credito virtuale: nessuna scommessa reale, nessun pagamento. Nessun metodo può garantire vincite. ") +
                    tr("Gambling can be addictive: if it is causing you problems, call the Italian national helpline 800 558822 (free and anonymous) or a local support service. Under-18s are not allowed.", "Il gioco d'azzardo può causare dipendenza: se il gioco ti crea problemi chiama il Telefono Verde Nazionale 800 558822 (gratuito e anonimo). Vietato ai minori di 18 anni."),
                    style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
            }
        }
        item {
            OutlinedButton(onClick = { cancella = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Text(tr("Delete all data", "Cancella tutti i dati"), color = Colori.Rosso)
            }
        }
        item {
            Text("MatchMind 1.3 · © Roberto Di Flumeri", style = MaterialTheme.typography.labelSmall, color = Colori.Grigio,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }

    if (ricarica) DialogoRicarica(onConferma = { vm.ricarica(it); ricarica = false }, onAnnulla = { ricarica = false })
    if (azzera) AlertDialog(
        onDismissRequest = { azzera = false },
        title = { Text(tr("Reset credit?", "Azzerare il credito?")) },
        text = { Text(tr("The balance of ${saldo.euro()} will be set to zero. You can then top up new virtual credit. Betslips and statistics are kept.", "Il saldo di ${saldo.euro()} verrà portato a zero. Potrai poi ricaricare un nuovo credito virtuale. Schedine e statistiche restano.")) },
        confirmButton = { TextButton(onClick = { vm.azzera(); azzera = false }) { Text(tr("Reset", "Azzera"), color = Colori.Arancio) } },
        dismissButton = { TextButton(onClick = { azzera = false }) { Text(tr("Cancel", "Annulla")) } },
        containerColor = Colori.Superficie,
        tonalElevation = 0.dp,
    )
    if (cancella) AlertDialog(
        onDismissRequest = { cancella = false },
        title = { Text(tr("Delete everything?", "Cancellare tutto?")) },
        text = { Text(tr("Betslips, transactions and accumulated experience will be deleted. This cannot be undone.", "Schedine, movimenti ed esperienza accumulata verranno eliminati. L'operazione non si può annullare.")) },
        confirmButton = { TextButton(onClick = { vm.cancellaTutto(); cancella = false }) { Text(tr("Delete", "Cancella"), color = Colori.Rosso) } },
        dismissButton = { TextButton(onClick = { cancella = false }) { Text(tr("Cancel", "Annulla")) } },
        containerColor = Colori.Superficie,
        tonalElevation = 0.dp,
    )
}

@Composable
fun DialogoRicarica(onConferma: (Double) -> Unit, onAnnulla: () -> Unit) {
    var importo by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onAnnulla,
        title = { Text(tr("Top up virtual credit", "Ricarica credito virtuale")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(100, 500, 1000).forEach { v -> AssistChip(onClick = { importo = v.toString() }, label = { Text("$v €") }) }
                }
                CampoImporto(importo, { importo = it }, tr("Amount", "Importo"))
            }
        },
        confirmButton = { TextButton(onClick = { leggiImporto(importo)?.let(onConferma) }, enabled = leggiImporto(importo) != null) { Text(tr("Top up", "Ricarica"), color = Colori.Verde) } },
        dismissButton = { TextButton(onClick = onAnnulla) { Text(tr("Cancel", "Annulla")) } },
        containerColor = Colori.Superficie,
        tonalElevation = 0.dp,
    )
}

@Composable
fun PrimoAvvio(vm: MatchMindViewModel) {
    var credito by remember { mutableStateOf("1000") }
    var puntata by remember { mutableStateOf("10") }
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(shape = RoundedCornerShape(28.dp), color = Colori.Superficie) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                com.matchmind.app.i18n.LanguageSwitch(accent = Colori.Verde, onAccent = Colori.Sfondo, textColor = Colori.Testo)
                Image(painterResource(R.drawable.app_logo), contentDescription = tr("MatchMind logo", "Logo MatchMind"), modifier = Modifier.size(110.dp).clip(RoundedCornerShape(24.dp)))
                Row {
                    Text(tr("Welcome to Match", "Benvenuto in Match"), style = MaterialTheme.typography.titleLarge)
                    Text("Mind", style = MaterialTheme.typography.titleLarge, color = Colori.Verde)
                }
                Text(tr("Choose the starting virtual credit and the stake per betslip. You can top it up or reset it whenever you like.", "Scegli il credito virtuale iniziale e la puntata per schedina. Potrai ricaricarlo o azzerarlo quando vuoi."),
                    textAlign = TextAlign.Center, color = Colori.Tenue)
                CampoImporto(credito, { credito = it }, tr("Starting credit", "Credito iniziale"))
                CampoImporto(puntata, { puntata = it }, tr("Stake per betslip", "Puntata per schedina"))
                Button(
                    onClick = {
                        val c = leggiImporto(credito)
                        val p = leggiImporto(puntata)
                        if (c != null && p != null) vm.configura(c, p)
                    },
                    enabled = leggiImporto(credito) != null && leggiImporto(puntata) != null,
                    modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Colori.Verde, contentColor = Colori.Sfondo),
                ) { Text(tr("Start", "Inizia"), fontWeight = FontWeight.Bold) }
                Text(tr("Virtual credit only · 18+ · © Roberto Di Flumeri", "Solo credito virtuale · 18+ · © Roberto Di Flumeri"), style = MaterialTheme.typography.labelSmall, color = Colori.Grigio)
            }
        }
    }
}

@Composable
fun DialogoProposta(vm: MatchMindViewModel, proposta: Repository.Proposta) {
    val pref by vm.preferenze.collectAsState()
    val s = proposta.schedina
    val movimenti by vm.movimenti.collectAsState()
    val saldo = com.matchmind.app.dominio.Contabilita.saldo(movimenti)
    val consiglio = G.consiglioPuntata(s.quotaTotale, saldo)
    val singola = s.strategia == com.matchmind.app.dominio.Strategia.SINGOLA
    val consigliata = consiglio?.puntata
    var puntata by remember(s) { mutableStateOf((consigliata ?: pref?.puntata ?: 10.0).toString().removeSuffix(".0").replace('.', ',')) }
    val importo = leggiImporto(puntata)
    val colore = coloreSport(s.sport)

    Dialog(onDismissRequest = vm::annullaProposta, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = Colori.Sfondo, modifier = Modifier.fillMaxSize()) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text(tr("Betslip ${com.matchmind.app.dominio.etichettaSport(s.sport)}", "Bolletta ${com.matchmind.app.dominio.etichettaSport(s.sport)}"),style = MaterialTheme.typography.headlineSmall, color = colore)
                    Text(tr("${s.pronostici.size} picks chosen from ${proposta.partiteAnalizzate} real matches analysed (${proposta.partiteConQuote} with odds)", "${s.pronostici.size} pronostici scelti tra ${proposta.partiteAnalizzate} partite reali analizzate (${proposta.partiteConQuote} con quote)"),
                        style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
                    Text(if (singola) tr("Single 80%: one match only. ", "Singola 80%: una sola partita. ") +
                        tr("Every pick has at least ", "Ogni pronostico ha almeno il ") +
                        tr("${G.PROBABILITA_SINGOLA.percentuale()}, odds and statistics each at least ${G.FONTE_MINIMA_SICURA.percentuale()}, ", "${G.PROBABILITA_SINGOLA.percentuale()}, quote e statistica ognuna almeno al ${G.FONTE_MINIMA_SICURA.percentuale()}, ") +
                        tr("the team has already got that result in at least ${G.STORICO_MINIMO_SICURA.percentuale()} of its matches ", "la squadra ha già ottenuto quel risultato in almeno il ${G.STORICO_MINIMO_SICURA.percentuale()} delle sue partite ") +
                        tr("and has not let down past predictions.", "e non ha deluso le previsioni passate.")
                    else tr("×5 betslip: 1 € pays ${s.quotaTotale.euro()}. Only matches of today and tomorrow; of all the combinations that pay at least 5 times the stake, this is the most likely one.",
                        "Bolletta ×5: 1 € ne paga ${s.quotaTotale.euro()}. Solo partite di oggi e domani; tra tutte le combinazioni che pagano almeno 5 volte la puntata, questa è la più probabile."),
                        style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
                    val pVittoria = s.probabilita
                    Text(tr("Estimated chance of winning it: ${pVittoria.percentualeFine()}. Out of 10 betslips like this, on average you win about ", "Probabilità stimata di vincerla: ${pVittoria.percentualeFine()}. Su 10 bollette così, in media ne vinci circa ") +
                        "${(pVittoria * 10).roundToInt()}. " + (if (singola) tr("100% safe doesn't exist: now and then one is lost.", "Sicura al 100% non esiste: ogni tanto una si perde.")
                            else tr("Several losses in a row are normal: that's the price of high odds.", "Perderne diverse di fila è normale: è il prezzo di una quota alta.")),
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colore)
                    val verificate = proposta.esperienze.sumOf { it.osservazioni }
                    if (verificate > 0)
                        Text(tr("Experience applied: $verificate matches already checked, ${proposta.esperienze.sumOf { it.squadre.size }} teams rated", "Esperienza applicata: $verificate partite già verificate, ${proposta.esperienze.sumOf { it.squadre.size }} squadre valutate"),
                            style = MaterialTheme.typography.bodyMedium, color = colore)
                }
                items(s.pronostici) { p ->
                    Scheda {
                        Etichetta("${Leghe.nome(p.evento.lega)} · ${p.evento.inizioMillis.dataOra()}")
                        Text("${p.evento.casa} – ${p.evento.ospite}", style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.scelta.descrivi(p.evento.casa, p.evento.ospite),
                                color = colore, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Pillola(p.quota.quota() + if (p.quotaStimata) "*" else "", Colori.Testo)
                        }
                        Etichetta(p.scelta.mercato.etichetta, colore)
                        Text(tr("Probability ${p.probabilita.percentuale()}", "Probabilità ${p.probabilita.percentuale()}") +
                            (p.pMercato?.let { tr(" · odds ${it.percentuale()}", " · quote ${it.percentuale()}") } ?: "") +
                            (p.pModello?.let { tr(" · statistics ${it.percentuale()}", " · statistica ${it.percentuale()}") } ?: ""),
                            style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
                        p.storico?.let { Text("✓ $it", style = MaterialTheme.typography.bodyMedium, color = colore) }
                    }
                }
                item {
                    Scheda(bordo = colore) {
                        Etichetta(tr("MatchMind's advice", "Consiglio di MatchMind"), colore)
                        if (consiglio != null) {
                            Text(tr("Stake ${consiglio.puntata.euro()} → win ${consiglio.vincita.euro()} ", "Punta ${consiglio.puntata.euro()} → vincita ${consiglio.vincita.euro()} ") +
                                tr("(profit ${consiglio.guadagno.euroConSegno()})", "(guadagno ${consiglio.guadagno.euroConSegno()})"),
                                style = MaterialTheme.typography.titleMedium, color = colore, fontWeight = FontWeight.Bold)
                            Text(tr("Fixed stake: ${G.PERCENTUALE_PUNTATA.percentuale()} of your credit (${saldo.euro()}), whatever the odds. ", "Puntata fissa: il ${G.PERCENTUALE_PUNTATA.percentuale()} del credito (${saldo.euro()}), qualunque sia la quota. ") +
                                (if (!singola) tr("Don't raise the stake to recover a loss.", "Non alzare la puntata per recuperare una perdita.") else
                                tr("Don't raise the stake to win more or to recover a loss: with low odds one lost betslip ", "Non alzare la puntata per guadagnare di più o per recuperare una perdita: con quote basse una bolletta persa ") +
                                tr("wipes out the profit of about ${kotlin.math.ceil(consiglio.puntata / consiglio.guadagno).toInt()} wins.", "si mangia il guadagno di circa ${kotlin.math.ceil(consiglio.puntata / consiglio.guadagno).toInt()} vinte.")),
                                style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
                            if (importo != null && importo != consiglio.puntata)
                                TextButton(onClick = { puntata = consiglio.puntata.toString().removeSuffix(".0") }) {
                                    Text(tr("Use the recommended stake", "Usa la puntata consigliata"), color = colore)
                                }
                        }
                        RigaValori(
                            Triple(tr("Total odds", "Quota totale"), s.quotaTotale.quota(), Colori.Testo),
                            Triple(tr("Win chance", "Prob. vincerla"), s.probabilita.percentualeFine(), colore),
                            Triple(tr("Potential win", "Vincita ipotetica"), importo?.let { (it * s.quotaTotale).euro() } ?: "–", Colori.Verde),
                        )
                        if (s.pronostici.any { it.quotaStimata }) Text(tr("* estimated odds: match not priced by the bookmaker", "* quota stimata: partita non quotata dal bookmaker"), style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
                        importo?.let {
                            val guadagno = it * (s.quotaTotale - 1)
                            // quante bollette vinte servono per recuperare una persa
                            val perRecuperare = kotlin.math.ceil(it / guadagno).toInt()
                            Text(tr("If you win you gain ${guadagno.euroConSegno()}; if you lose you lose ${it.euro()}. ", "Se vinci guadagni ${guadagno.euroConSegno()}; se perdi perdi ${it.euro()}. ") +
                                (if (singola) tr("One lost betslip wipes out the profit of about $perRecuperare wins.", "Una bolletta persa si mangia il guadagno di circa $perRecuperare vinte.")
                                else tr("One win pays back about ${kotlin.math.floor(guadagno / it).toInt()} lost betslips.", "Una vinta ripaga circa ${kotlin.math.floor(guadagno / it).toInt()} bollette perse.")),
                                style = MaterialTheme.typography.bodyMedium, color = Colori.Arancio)
                        }
                        CampoImporto(puntata, { puntata = it }, tr("Stake", "Puntata"))
                        Button(onClick = { importo?.let(vm::gioca) }, enabled = importo != null, modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = colore, contentColor = Colori.Sfondo)) {
                            Text(tr("Play ${importo?.euro() ?: ""}", "Gioca ${importo?.euro() ?: ""}"), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = vm::annullaProposta, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text(tr("Cancel", "Annulla"), color = Colori.Tenue) }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

// ── Backup (cambio telefono) ─────────────────────────────────────────────────

@Composable
private fun SchedaBackup(vm: MatchMindViewModel) {
    var daImportare by remember { mutableStateOf<android.net.Uri?>(null) }
    val esporta = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(vm::esportaBackup) }
    val importa = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri -> daImportare = uri }

    Scheda {
        Etichetta("Backup")
        Text(tr("Save your whole history to a file: betslips, picks, credit and transactions, statistics, learned experience and settings. ", "Salva in un file tutto lo storico: schedine, pronostici, credito e movimenti, statistiche, esperienza appresa e impostazioni. ") +
            tr("On the new phone install MatchMind, import the file and pick up where you left off. ", "Sul nuovo telefono installa MatchMind, importa il file e riparti dallo stesso stato. ") +
            tr("Save it to Google Drive, email it to yourself or copy it via USB.", "Salvalo su Google Drive, inviatelo per email o copialo via USB."),
            style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { esporta.launch(vm.nomeFileBackup()) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Colori.Verde, contentColor = Colori.Sfondo)) { Text(tr("Export backup", "Esporta backup")) }
            OutlinedButton(onClick = { importa.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text(tr("Import backup", "Importa backup"), color = Colori.Verde) }
        }
    }

    daImportare?.let { uri ->
        AlertDialog(
            onDismissRequest = { daImportare = null },
            title = { Text(tr("Restore the backup?", "Ripristinare il backup?")) },
            text = { Text(tr("Current betslips, credit, statistics and experience will be replaced with those in the file. ", "Schedine, credito, statistiche ed esperienza attuali verranno sostituiti con quelli del file. ") +
                tr("If the file is not valid, nothing is changed.", "Se il file non è valido non viene modificato niente.")) },
            confirmButton = { TextButton(onClick = { vm.importaBackup(uri); daImportare = null }) { Text(tr("Restore", "Ripristina"), color = Colori.Arancio) } },
            dismissButton = { TextButton(onClick = { daImportare = null }) { Text(tr("Cancel", "Annulla")) } },
            containerColor = Colori.Superficie,
            tonalElevation = 0.dp,
        )
    }
}
