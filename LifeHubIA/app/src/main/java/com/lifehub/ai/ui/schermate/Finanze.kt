// LifeHub AI — Finanze personali: entrate, uscite, budget per categoria, spese ricorrenti. © Roberto Di Flumeri
package com.lifehub.ai.ui.schermate

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifehub.ai.dominio.*
import com.lifehub.ai.ui.AppViewModel
import com.lifehub.ai.ui.C
import com.lifehub.ai.ui.componenti.*
import java.time.LocalDate
import java.time.YearMonth
import com.lifehub.ai.i18n.tr

@Composable
fun FinanzeSchermata(vm: AppViewModel, indietro: () -> Unit) {
    val oggi by vm.oggi.collectAsState()
    val movimenti by vm.movimenti.collectAsState()
    val budget by vm.budget.collectAsState()
    var mese by remember { mutableStateOf(YearMonth.from(oggi)) }
    var vista by remember { mutableStateOf("movimenti") }
    var modifica by remember { mutableStateOf<Movimento?>(null) }
    var budgetDa by remember { mutableStateOf<CategoriaSpesa?>(null) }
    val tot = Report.totali(movimenti, mese)
    val delMese = Report.delMese(movimenti, mese)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 90.dp)) {
            item { BarraTitolo(tr("Finances", "Finanze"), tr("Income, expenses and budget", "Entrate, uscite e budget"), indietro) }
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton({ mese = mese.minusMonths(1) }) { Icon(Icons.Filled.ChevronLeft, tr("Previous month", "Mese precedente")) }
                        Text(Formati.meseAnno(mese.atDay(1)), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        IconButton({ mese = mese.plusMonths(1) }, enabled = mese < YearMonth.from(oggi)) { Icon(Icons.Filled.ChevronRight, tr("Next month", "Mese successivo")) }
                    }
                    Scheda(brush = C.GradienteCard, bordo = C.Bordo2) {
                        Text(tr("Month balance", "Saldo del mese"), color = C.Tenue, fontSize = 13.sp)
                        Text(Formati.euro(tot.saldoCent), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = if (tot.saldoCent >= 0) C.Testo else C.Rosso)
                        Spacer(Modifier.height(10.dp))
                        Row {
                            Totale(tr("Income", "Entrate"), tot.entrateCent, C.Verde, Icons.Filled.ArrowDownward, Modifier.weight(1f))
                            Totale(tr("Expenses", "Uscite"), tot.usciteCent, C.Rosa, Icons.Filled.ArrowUpward, Modifier.weight(1f))
                        }
                        if (tot.entrateCent > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(tr("You've put aside ${tot.risparmioPerc.coerceAtLeast(0)}% of your income", "Hai messo da parte il ${tot.risparmioPerc.coerceAtLeast(0)}% delle entrate"), fontSize = 13.sp, color = C.Tenue)
                        }
                        if (mese == YearMonth.from(oggi) && tot.usciteCent > 0) {
                            Text(tr("Projected expenses at month end: ${Formati.euro(Report.proiezioneUscite(movimenti, oggi), true)}", "Proiezione uscite a fine mese: ${Formati.euro(Report.proiezioneUscite(movimenti, oggi), true)}"), fontSize = 13.sp, color = C.Tenue)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Chips(listOf("movimenti" to tr("Transactions", "Movimenti"), "budget" to tr("Budget", "Budget"), "categorie" to tr("By category", "Per categoria")), vista) { vista = it }
                    Spacer(Modifier.height(8.dp))
                }
            }
            when (vista) {
                "movimenti" -> {
                    if (delMese.isEmpty()) item { Box(Modifier.padding(16.dp)) { Vuoto(Icons.Filled.Receipt, tr("No transactions this month. Tap + or tell the assistant \"I spent 20 euros on fuel\".", "Nessun movimento in questo mese. Tocca + oppure scrivi all'assistente \"ho speso 20 euro di benzina\".")) } }
                    items(delMese, key = { it.id }) { m -> RigaMovimento(m, oggi) { modifica = m } }
                }
                "budget" -> {
                    item { Text(tr("Tap a category to set the monthly limit.", "Tocca una categoria per impostare il limite mensile."), color = C.Tenue, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
                    items(CategoriaSpesa.uscite.sortedByDescending { c -> budget.any { it.categoria == c } }) { c ->
                        val b = budget.firstOrNull { it.categoria == c }
                        val speso = Report.spesoCategoria(movimenti, mese, c)
                        Scheda(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), padding = 12, onClick = { budgetDa = c }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).padding(0.dp)) { Ciambella(listOf(1f), listOf(C.spesa(c)), Modifier.fillMaxSize(), 5f) }
                                Spacer(Modifier.width(10.dp))
                                Text(c.etichetta, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                Text(Formati.euro(speso, true) + (b?.let { " / " + Formati.euro(it.limiteCent, true) } ?: ""), fontSize = 13.sp, color = C.Tenue)
                            }
                            if (b != null) {
                                val p = speso.toFloat() / b.limiteCent
                                Spacer(Modifier.height(8.dp))
                                BarraProgresso(p, if (p > 1f) C.Rosso else if (p > .8f) C.Arancio else C.spesa(c))
                                if (p > 1f) Text(tr("Over by ${Formati.euro(speso - b.limiteCent, true)}", "Superato di ${Formati.euro(speso - b.limiteCent, true)}"), fontSize = 12.sp, color = C.Rosso, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
                else -> {
                    val cat = Report.spesePerCategoria(movimenti, mese)
                    item {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            if (cat.isEmpty()) Vuoto(Icons.Filled.PieChart, tr("No expenses this month.", "Nessuna spesa in questo mese."))
                            else Scheda {
                                Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
                                    Ciambella(cat.map { it.second.toFloat() }, cat.map { C.spesa(it.first) }, Modifier.size(180.dp))
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(tr("Expenses", "Uscite"), color = C.Tenue, fontSize = 12.sp)
                                        Text(Formati.euro(tot.usciteCent, true), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                cat.forEach { (c, v) ->
                                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(12.dp)) { Ciambella(listOf(1f), listOf(C.spesa(c)), Modifier.fillMaxSize(), 6f) }
                                        Spacer(Modifier.width(10.dp))
                                        Text(c.etichetta, Modifier.weight(1f), fontSize = 14.sp)
                                        Text("${(v * 100 / tot.usciteCent.coerceAtLeast(1))}%", color = C.Tenue, fontSize = 13.sp, modifier = Modifier.padding(end = 10.dp))
                                        Text(Formati.euro(v), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton({ modifica = Movimento(tipo = TipoMovimento.USCITA, importoCent = 0, categoria = CategoriaSpesa.SPESA, descrizione = "",
            giorno = (if (mese == YearMonth.from(oggi)) oggi else mese.atEndOfMonth()).toEpochDay()) },
            Modifier.align(Alignment.BottomEnd).padding(18.dp), containerColor = C.Indaco, contentColor = Color.White) { Icon(Icons.Filled.Add, tr("New transaction", "Nuovo movimento")) }
    }

    modifica?.let { m ->
        ModuloMovimento(m, onSalva = { vm.salva(it); modifica = null }, onChiudi = { modifica = null }, onElimina = if (m.id != 0L) ({ vm.elimina(m); modifica = null }) else null)
    }
    budgetDa?.let { c ->
        var testo by remember(c) { mutableStateOf(testoImporto(budget.firstOrNull { it.categoria == c }?.limiteCent)) }
        Modulo(tr("Budget: ${c.etichetta}", "Budget: ${c.etichetta}"), onSalva = { vm.salvaBudget(c, centesimiDa(testo) ?: 0); budgetDa = null }, onChiudi = { budgetDa = null }) {
            Text(tr("Monthly spending limit. Leave empty to remove it.", "Limite mensile di spesa. Lascia vuoto per toglierlo."), color = C.Tenue, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Campo(testo, { testo = it }, tr("Limit (€)", "Limite (€)"), numerico = true)
        }
    }
}

@Composable
private fun Totale(titolo: String, cent: Long, colore: Color, icona: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconaTonda(icona, colore, 34)
        Spacer(Modifier.width(8.dp))
        Column { Text(titolo, fontSize = 12.sp, color = C.Tenue); Text(Formati.euro(cent, true), fontWeight = FontWeight.Bold, color = colore) }
    }
}

@Composable
private fun RigaMovimento(m: Movimento, oggi: LocalDate, onClick: () -> Unit) {
    val entrata = m.tipo == TipoMovimento.ENTRATA
    Scheda(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), padding = 12, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconaTonda(if (entrata) Icons.Filled.ArrowDownward else iconaSpesa(m.categoria), C.spesa(m.categoria), 38)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(m.descrizione, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(m.categoria.etichetta + " · " + Formati.relativo(LocalDate.ofEpochDay(m.giorno), oggi) + if (m.ricorrente) tr(" · every month", " · ogni mese") else "", fontSize = 12.sp, color = C.Tenue)
            }
            Text((if (entrata) "+" else "−") + Formati.euro(m.importoCent), fontWeight = FontWeight.Bold, color = if (entrata) C.Verde else C.Testo)
        }
    }
}

fun iconaSpesa(c: CategoriaSpesa) = when (c) {
    CategoriaSpesa.CASA -> Icons.Filled.Home; CategoriaSpesa.SPESA -> Icons.Filled.ShoppingCart; CategoriaSpesa.BOLLETTE -> Icons.Filled.Bolt
    CategoriaSpesa.TRASPORTI -> Icons.Filled.DirectionsCar; CategoriaSpesa.SALUTE -> Icons.Filled.LocalHospital; CategoriaSpesa.ABBONAMENTI -> Icons.Filled.Subscriptions
    CategoriaSpesa.RISTORANTI -> Icons.Filled.Restaurant; CategoriaSpesa.SVAGO -> Icons.Filled.SportsEsports; CategoriaSpesa.SHOPPING -> Icons.Filled.ShoppingBag
    CategoriaSpesa.ISTRUZIONE -> Icons.Filled.School; CategoriaSpesa.ALTRO -> Icons.Filled.MoreHoriz
    CategoriaSpesa.STIPENDIO -> Icons.Filled.Work; CategoriaSpesa.ENTRATE_EXTRA -> Icons.Filled.Savings
}

@Composable
private fun ModuloMovimento(iniziale: Movimento, onSalva: (Movimento) -> Unit, onChiudi: () -> Unit, onElimina: (() -> Unit)?) {
    var tipo by remember { mutableStateOf(iniziale.tipo) }
    var importo by remember { mutableStateOf(testoImporto(iniziale.importoCent.takeIf { it > 0 })) }
    var categoria by remember { mutableStateOf(iniziale.categoria) }
    var descrizione by remember { mutableStateOf(iniziale.descrizione) }
    var giorno by remember { mutableStateOf(LocalDate.ofEpochDay(iniziale.giorno)) }
    var ricorrente by remember { mutableStateOf(iniziale.ricorrente) }
    val cent = centesimiDa(importo)
    Modulo(if (iniziale.id == 0L) tr("New transaction", "Nuovo movimento") else tr("Edit transaction", "Modifica movimento"), salvabile = cent != null && cent > 0, onChiudi = onChiudi, onElimina = onElimina, onSalva = {
        onSalva(iniziale.copy(tipo = tipo, importoCent = cent ?: 0, categoria = categoria, descrizione = descrizione.trim().ifBlank { categoria.etichetta },
            giorno = giorno.toEpochDay(), ricorrente = ricorrente))
    }) {
        Chips(listOf("USCITA" to tr("Expense", "Uscita"), "ENTRATA" to tr("Income", "Entrata")), tipo.name) {
            tipo = TipoMovimento.valueOf(it)
            categoria = if (tipo == TipoMovimento.ENTRATA) CategoriaSpesa.STIPENDIO else CategoriaSpesa.SPESA
        }
        Spacer(Modifier.height(10.dp))
        Campo(importo, { importo = it }, tr("Amount (€)", "Importo (€)"), numerico = true, segnaposto = tr("E.g. 12.50", "Es. 12,50"))
        Selettore(tr("Category", "Categoria"), if (tipo == TipoMovimento.ENTRATA) CategoriaSpesa.entrate else CategoriaSpesa.uscite, categoria, { it.etichetta }) { categoria = it }
        Campo(descrizione, {
            descrizione = it
            if (tipo == TipoMovimento.USCITA && iniziale.id == 0L) LinguaggioIt.categoriaSpesa(it).let { c -> if (c != CategoriaSpesa.ALTRO) categoria = c }
        }, tr("Description", "Descrizione"))
        CampoData(tr("Date", "Data"), giorno, { if (it != null) giorno = it })
        Interruttore(tr("Repeats every month", "Si ripete ogni mese"), tr("E.g. rent, subscriptions, salary", "Es. affitto, abbonamenti, stipendio"), ricorrente) { ricorrente = it }
    }
}
