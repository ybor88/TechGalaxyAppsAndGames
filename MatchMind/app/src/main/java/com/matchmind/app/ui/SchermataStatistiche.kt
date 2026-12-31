package com.matchmind.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.matchmind.app.dominio.Contabilita
import com.matchmind.app.dominio.Esperienza
import com.matchmind.app.dominio.Leghe
import com.matchmind.app.dominio.Sport
import com.matchmind.app.dominio.StatoSchedina
import com.matchmind.app.i18n.tr

// Statistiche: andamento mensile, saldo, rendimento del metodo e apprendimento. © Roberto Di Flumeri

@Composable
fun SchermataStatistiche(vm: MatchMindViewModel) {
    val movimenti by vm.movimenti.collectAsState()
    val schedine by vm.schedine.collectAsState()
    val esperienze by vm.esperienza.collectAsState()
    val inAttesa by vm.osservazioniInAttesa.collectAsState()
    var filtro by rememberSaveable { mutableStateOf<Sport?>(null) }

    val sport = filtro
    val chiuse = vm.schedineChiuse(sport)
    val mesi = Contabilita.riepilogoMensile(chiuse)
    val giocate = schedine.count { sport == null || it.schedina.sport == sport.name }
    val vinte = chiuse.count { it.stato == StatoSchedina.VINTA }
    val perse = chiuse.count { it.stato == StatoSchedina.PERSA }
    val puntato = chiuse.filter { it.stato != StatoSchedina.RIMBORSATA }.sumOf { it.puntata }
    val incassato = chiuse.filter { it.stato == StatoSchedina.VINTA || it.stato == StatoSchedina.CASHOUT }.sumOf { it.vincita }
    val utile = incassato - puntato
    val verita = Contabilita.verita(chiuse)

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text(tr("Statistics", "Statistiche"), style = MaterialTheme.typography.headlineSmall) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to tr("All", "Tutto"), Sport.CALCIO to tr("Football", "Calcio"), Sport.BASKET to tr("Basketball", "Basket")).forEach { (s, t) ->
                    FilterChip(selected = filtro == s, onClick = { filtro = s }, label = { Text(t) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = (if (s == Sport.BASKET) Colori.Arancio else Colori.Verde).copy(alpha = 0.2f),
                            selectedLabelColor = if (s == Sport.BASKET) Colori.Arancio else Colori.Verde))
                }
            }
        }
        item {
            Scheda(bordo = if (utile >= 0) Colori.Verde.copy(alpha = 0.6f) else Colori.Rosso.copy(alpha = 0.6f)) {
                Etichetta(tr("Does the method create credit or debt?", "Il metodo crea credito o debito?"))
                Text(if (chiuse.isEmpty()) tr("No closed betslips yet", "Ancora nessuna schedina chiusa") else if (utile >= 0) tr("Credit ${utile.euroConSegno()}", "Credito ${utile.euroConSegno()}") else tr("Debt ${utile.euroConSegno()}", "Debito ${utile.euroConSegno()}"),
                    style = MaterialTheme.typography.headlineSmall, color = if (chiuse.isEmpty()) Colori.Tenue else if (utile >= 0) Colori.Verde else Colori.Rosso)
                RigaValori(
                    Triple(tr("Played", "Giocate"), "$giocate", Colori.Testo),
                    Triple(tr("Won", "Vinte"), "$vinte", Colori.Verde),
                    Triple(tr("Lost", "Perse"), "$perse", Colori.Rosso),
                )
                RigaValori(
                    Triple(tr("Staked", "Puntato"), puntato.euro(), Colori.Testo),
                    Triple(tr("Collected", "Incassato"), incassato.euro(), Colori.Verde),
                    Triple(tr("Return", "Rendimento"), if (puntato > 0) (utile / puntato).percentuale() else "–", if (utile >= 0) Colori.Verde else Colori.Rosso),
                )
            }
        }
        item { CartaVerita(verita) }
        item { CartaMotore(vm) }
        item {
            Scheda {
                Text(tr("Monthly trend", "Andamento mensile"), style = MaterialTheme.typography.titleMedium)
                if (mesi.isEmpty()) Text(tr("The chart appears once the first betslip has been checked.", "Il grafico compare quando la prima schedina viene verificata."), color = Colori.Tenue)
                else {
                    GraficoMensile(mesi)
                    HorizontalDivider(color = Colori.Bordo)
                    mesi.takeLast(6).reversed().forEach { m ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(m.mese.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", linguaDate)).replaceFirstChar { it.uppercase() },
                                modifier = Modifier.weight(1.3f))
                            Text("+${m.incassato.euro()}", color = Colori.Verde, modifier = Modifier.weight(1f))
                            Text("-${m.perso.euro()}", color = Colori.Rosso, modifier = Modifier.weight(1f))
                            Text(m.netto.euroConSegno(), fontWeight = FontWeight.Bold, color = if (m.netto >= 0) Colori.Verde else Colori.Rosso, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        if (filtro == null) {
            item {
                Scheda {
                    Text(tr("Balance over time", "Saldo nel tempo"), style = MaterialTheme.typography.titleMedium)
                    val punti = Contabilita.andamento(movimenti)
                    if (punti.size < 2) Text(tr("At least two transactions are needed.", "Servono almeno due movimenti."), color = Colori.Tenue) else GraficoSaldo(punti)
                    Text(tr("Includes top-ups and resets of the virtual credit.", "Comprende ricariche e azzeramenti del credito virtuale."), style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
                }
            }
        }
        (if (sport == null) Sport.entries else listOf(sport)).forEach { s ->
            item { CartaEsperienza(esperienze[s] ?: Esperienza.vuota(s), inAttesa[s] ?: 0) }
        }
        item {
            Scheda {
                Text(tr("How MatchMind thinks", "Come ragiona MatchMind"), style = MaterialTheme.typography.titleMedium)
                Text(tr("• Market: the bookmaker's real odds (1X2 and Under/Over) become probabilities once the margin is removed.\n", "• Mercato: le quote reali del bookmaker (1X2 e Under/Over) diventano probabilità togliendo il margine.\n") +
                    tr("• Statistics: football with a Poisson model on goals scored and conceded, basketball with point differential; home advantage.\n", "• Statistica: calcio con modello di Poisson sui gol fatti e subiti, basket con la differenza punti; vantaggio del campo di casa.\n") +
                    tr("• Goals: draw, double chance, Goal/NoGoal and Under/Over come from expected goals consistent with the odds.\n", "• Gol: dai gol attesi coerenti con le quote si ricavano pareggio, doppia chance, Goal/NoGoal e Under/Over.\n") +
                    tr("• Experience: every analysed match is compared with the real result. The model learns how much to weigh market and statistics, corrects the probabilities of each pick type and rewards the most predictable leagues.\n", "• Esperienza: ogni partita analizzata viene confrontata con il risultato reale. Il modello impara quanto pesare mercato e statistica, corregge le probabilità di ogni tipo di pronostico e premia le leghe più prevedibili.\n") +
                    tr("• Football and Basketball betslips: matches of today and tomorrow, from the most likely pick downwards, at most 3; odds and statistics must agree and unreliable teams are left out. Replayed on 21,248 real football matches of 11 leagues (2021–2026): 72% of 1,051 betslips won, at average odds of 1.33. Basketball uses the same rules, but has not been replayed on past seasons.\n", "• Bolletta Calcio e Bolletta Basket: partite di oggi e domani, dal pronostico più probabile a scendere, al massimo 3; quote e statistica devono essere d'accordo e le squadre inaffidabili restano fuori. Rigiocate 21.248 partite vere di calcio di 11 campionati (2021–2026): vinte il 72% di 1.051 bollette, a quota media 1,33. Il basket usa le stesse regole, ma non è stato rigiocato sulle stagioni passate.\n") +
                    tr("• A multiple betslip only wins if every pick is right, and the bookmaker's margin multiplies on each match. The chart honestly shows whether the method creates credit or debt over time.", "• Una schedina multipla vince solo se tutti i pronostici sono giusti, e il margine del bookmaker si moltiplica su ogni partita. Il grafico mostra onestamente se nel tempo il metodo crea credito o debito."),
                    style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
            }
        }
    }
}

@Composable
fun CartaEsperienza(e: Esperienza, inAttesa: Int) {
    val colore = if (e.sport == Sport.CALCIO) Colori.Verde else Colori.Arancio
    Scheda {
        Text(tr("Experience ${e.sport.etichetta.lowercase()}", "Esperienza ${e.sport.etichetta.lowercase()}"), style = MaterialTheme.typography.titleMedium, color = colore)
        if (e.osservazioni == 0) {
            Text(tr("No finished matches to learn from yet. Every generated betslip records all analysed matches: after the check the model starts learning.", "Nessuna partita conclusa da cui imparare. Ogni schedina generata registra tutte le partite analizzate: dopo la verifica il modello inizia a imparare."),
                style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
            if (inAttesa > 0) Text(tr("Matches awaiting a result: $inAttesa", "Partite in attesa di risultato: $inAttesa"), style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
            return@Scheda
        }
        RigaValori(
            Triple(tr("Matches studied", "Partite studiate"), "${e.osservazioni}", Colori.Testo),
            Triple(tr("Favourites won (single match)", "Favorite vincenti (partita singola)"), e.precisione.percentuale(), colore),
            Triple(tr("Odds weight", "Peso quote"), e.pesoMercato.percentuale(), Colori.Testo),
        )
        if (e.osservazioni < Esperienza.MINIMO_PER_IMPARARE) {
            Text(tr("Few matches so far: corrections stay cautious until ${Esperienza.MINIMO_PER_IMPARARE}.", "Ancora poche partite: le correzioni restano prudenti fino a ${Esperienza.MINIMO_PER_IMPARARE}."), style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
        }
        e.brierCombinato?.let { b ->
            Text(tr("Mean error (Brier): ${String.format(java.util.Locale.ITALY, "%.3f", b)}", "Errore medio (Brier): ${String.format(java.util.Locale.ITALY, "%.3f", b)}") +
                (e.brierMercato?.let { tr(" · odds only ${String.format(java.util.Locale.ITALY, "%.3f", it)}", " · solo quote ${String.format(java.util.Locale.ITALY, "%.3f", it)}") } ?: ""),
                style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
        }
        if (e.riepilogo.isNotEmpty()) {
            HorizontalDivider(color = Colori.Bordo)
            Etichetta(tr("By pick type: predicted vs happened", "Per tipo di pronostico: previsto vs avvenuto"))
            e.riepilogo.forEach { r ->
                Row(Modifier.fillMaxWidth()) {
                    Text(r.mercato.etichetta, modifier = Modifier.weight(1.4f))
                    Text("${r.n}", color = Colori.Tenue, modifier = Modifier.weight(0.5f))
                    Text(r.prevista.percentuale(), modifier = Modifier.weight(0.6f))
                    Text(r.reale.percentuale(), fontWeight = FontWeight.Bold,
                        color = if (r.reale >= r.prevista - 0.03) Colori.Verde else Colori.Rosso, modifier = Modifier.weight(0.6f))
                }
            }
        }
        val fasce = e.fasce[com.matchmind.app.dominio.Mercato.VINCENTE].orEmpty().filter { it.n > 0 }
        if (fasce.isNotEmpty()) {
            HorizontalDivider(color = Colori.Bordo)
            Etichetta(tr("Winner calibration: predicted vs actual", "Calibrazione del vincente: prevista vs reale"))
            fasce.forEach { f ->
                Row(Modifier.fillMaxWidth()) {
                    Text(f.etichetta, modifier = Modifier.weight(1f))
                    Text(tr("${f.n} predictions", "${f.n} previsioni"), color = Colori.Tenue, modifier = Modifier.weight(1f))
                    Text(f.prevista.percentuale(), modifier = Modifier.weight(0.7f))
                    Text(f.reale.percentuale(), fontWeight = FontWeight.Bold,
                        color = if (f.reale >= f.prevista - 0.03) Colori.Verde else Colori.Rosso, modifier = Modifier.weight(0.7f))
                }
            }
        }
        val leghe = e.leghe.values.filter { it.n >= 5 }.sortedByDescending { it.fattore }
        if (leghe.isNotEmpty()) {
            HorizontalDivider(color = Colori.Bordo)
            Etichetta(tr("Most predictable leagues", "Leghe più prevedibili"))
            leghe.take(6).forEach { l ->
                Row(Modifier.fillMaxWidth()) {
                    Text(Leghe.nome(l.lega), modifier = Modifier.weight(1.4f))
                    Text("${l.vinte}/${l.n}", color = Colori.Tenue, modifier = Modifier.weight(0.7f))
                    Text("×${String.format(java.util.Locale.ITALY, "%.2f", l.fattore)}",
                        color = if (l.fattore >= 1) Colori.Verde else Colori.Rosso, modifier = Modifier.weight(0.6f))
                }
            }
        }
    }
}

/** Percentuale vinta contro quella che servirebbe per andare in pari: il numero che dice se il metodo rende. */
@Composable
fun CartaVerita(v: com.matchmind.app.dominio.Verita?) {
    val colore = when { v == null -> Colori.Tenue; v.rende -> Colori.Verde; else -> Colori.Rosso }
    Scheda(bordo = colore.copy(alpha = 0.6f)) {
        Etichetta(tr("The truth in the numbers", "La verità sui numeri"), colore)
        if (v == null) {
            Text(tr("Appears once at least one betslip is won or lost.", "Compare quando almeno una bolletta è vinta o persa."), color = Colori.Tenue)
        } else {
            RigaValori(
                Triple(tr("Won", "Vinte"), v.percentualeVinte.percentuale(), colore),
                Triple(tr("To break even", "Per andare in pari"), v.percentualePareggio.percentuale(), Colori.Testo),
                Triple(tr("Average odds", "Quota media"), v.quotaMedia.quota(), Colori.Testo),
            )
            Text(tr("${v.vinte} won of ${v.decise} settled · net ${v.netto.euroConSegno()}", "${v.vinte} vinte su ${v.decise} decise · netto ${v.netto.euroConSegno()}"),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colore)
            Text(
                (if (v.rende) tr("For now you win more than you need to break even. With few betslips it may be luck: see if it holds over the months. ", "Per ora vinci più di quanto serve per andare in pari. Con poche bollette può essere fortuna: guarda se regge nei mesi. ")
                else tr("With average odds of ${v.quotaMedia.quota()} you need to win at least ${v.percentualePareggio.percentuale()} of betslips ", "Con quota media ${v.quotaMedia.quota()} devi vincere almeno il ${v.percentualePareggio.percentuale()} delle bollette ") +
                    tr("just not to lose: for now you're not there. ", "solo per non perdere: per ora non ci arrivi. ")) +
                    tr("To earn ${com.matchmind.app.dominio.Verita.OBIETTIVO_GIORNALIERO.euro()} with one win at these odds ", "Per guadagnare ${com.matchmind.app.dominio.Verita.OBIETTIVO_GIORNALIERO.euro()} con una vinta a questa quota ") +
                    tr("you'd have to stake ${v.puntataPerObiettivo.euro()}, and one loss would take it all away.", "dovresti puntare ${v.puntataPerObiettivo.euro()}, e una persa te li toglierebbe tutti."),
                style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
        }
    }
}

/** Come va il motore esperienza quando gioca da solo: le percentuali crescono giorno per giorno. */
@Composable
fun CartaMotore(vm: MatchMindViewModel) {
    val automatiche by vm.automatiche.collectAsState()
    val esperienze by vm.esperienza.collectAsState()
    val imparate = esperienze.values.sumOf { it.osservazioni }
    Scheda(bordo = Colori.Arancio.copy(alpha = 0.6f)) {
        Etichetta(tr("The engine plays on its own", "Il motore gioca da solo"), Colori.Arancio)
        Text(tr("Every day the engine plays its own Football betslip and Basketball betslip with ${com.matchmind.app.dati.Repository.PUNTATA_AUTOMATICA.euro()} ", "Ogni giorno il motore si gioca la sua Bolletta Calcio e la sua Bolletta Basket con ${com.matchmind.app.dati.Repository.PUNTATA_AUTOMATICA.euro()} ") +
            tr("of fake credit: your balance doesn't change. It uses the same experience it uses for your betslips.", "di credito finto: il tuo saldo non cambia. Usa la stessa esperienza che usa per le tue bollette."),
            style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
        Text(tr("Matches it has learned from: $imparate", "Partite da cui ha imparato: $imparate"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        if (automatiche.isEmpty()) {
            Text(tr("No betslips yet: tap \"Run experience engine\" on Home or wait for the next automatic run.", "Nessuna bolletta ancora: premi \"Lancia motore esperienza\" in Home o aspetta il prossimo giro automatico."),
                style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
        }
        val scala = com.matchmind.app.dominio.Strategia.SCALA
        // le bollette dei metodi precedenti restano nello storico
        val vecchie = listOf(com.matchmind.app.dominio.Strategia.CINQUE, com.matchmind.app.dominio.Strategia.SINGOLA, com.matchmind.app.dominio.Strategia.SICURA)
            .filter { t -> automatiche.any { it.strategia == t.name } }.map { Triple(it, null as Sport?, it.etichetta + tr(" (old method)", " (vecchio metodo)")) }
        (listOf(Triple(scala, Sport.CALCIO, tr("Football betslip", "Bolletta Calcio")), Triple(scala, Sport.BASKET, tr("Basketball betslip", "Bolletta Basket"))) + vecchie).forEach { (tipo, sport, nome) ->
            val inCorso = automatiche.count { it.strategia == tipo.name && (sport == null || it.sport == sport.name) && it.chiusaIl == null }
            val v = Contabilita.verita(vm.chiuseAutomatiche(tipo, sport))
            HorizontalDivider(color = Colori.Bordo)
            Text(nome, style = MaterialTheme.typography.titleMedium)
            if (v == null) {
                Text(if (inCorso > 0) tr("$inCorso awaiting results", "$inCorso in attesa dei risultati") else tr("Nothing played yet", "Ancora nessuna giocata"), color = Colori.Tenue)
            } else {
                val colore = if (v.rende) Colori.Verde else Colori.Rosso
                RigaValori(
                    Triple(tr("Won", "Vinte"), "${v.vinte}/${v.decise} · ${v.percentualeVinte.percentuale()}", colore),
                    Triple(tr("To break even", "Per andare in pari"), v.percentualePareggio.percentuale(), Colori.Testo),
                    Triple(tr("Fake net", "Netto finto"), v.netto.euroConSegno(), colore),
                )
                if (inCorso > 0) Text(tr("$inCorso awaiting results", "$inCorso in attesa dei risultati"), style = MaterialTheme.typography.bodyMedium, color = Colori.Tenue)
            }
        }
    }
}
