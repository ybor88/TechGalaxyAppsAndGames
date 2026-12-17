// LifeHub AI — Report: andamento finanze, spese per categoria, produttività, salute e consigli. © Roberto Di Flumeri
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
import com.lifehub.ai.dominio.*
import com.lifehub.ai.ui.AppViewModel
import com.lifehub.ai.ui.C
import com.lifehub.ai.ui.componenti.*
import java.time.YearMonth
import com.lifehub.ai.i18n.tr

@Composable
fun ReportSchermata(vm: AppViewModel) {
    val s by vm.istantanea.collectAsState()
    val oggi = s.oggi
    val andamento = Report.andamento(s.movimenti, oggi, 6)
    val mese = YearMonth.from(oggi)
    val cat = Report.spesePerCategoria(s.movimenti, mese)
    val tot = Report.totali(s.movimenti, mese)
    val fatte = Report.completatePerGiorno(s.attivita, oggi)
    val consigli = remember(s) { Suggerimenti.tutti(s).filter { it.priorita > 0 } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BarraTitolo("Report", Formati.meseAnno(oggi))
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kpi(tr("Month balance", "Saldo mese"), Formati.euro(tot.saldoCent, true), if (tot.saldoCent >= 0) C.Verde else C.Rosso, Modifier.weight(1f))
                Kpi(tr("Tasks done", "Attività fatte"), tr("${fatte.sum()} this week", "${fatte.sum()} in settimana"), C.Blu, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kpi(tr("Habits", "Abitudini"), tr("${Abitudini.completamentoSettimana(s.abitudini, s.registro, oggi)}% in 7 days", "${Abitudini.completamentoSettimana(s.abitudini, s.registro, oggi)}% in 7 gg"), C.Rosa, Modifier.weight(1f))
                Kpi(tr("Workout", "Allenamento"), tr("${Report.minutiAllenamentoSettimana(s.allenamenti, oggi)} min in 7 days", "${Report.minutiAllenamentoSettimana(s.allenamenti, oggi)} min in 7 gg"), C.Teal, Modifier.weight(1f))
            }

            Sezione(tr("Income and expenses (6 months)", "Entrate e uscite (6 mesi)"), Icons.Filled.ShowChart)
            Scheda {
                GraficoEntrateUscite(andamento.map { it.entrateCent / 100f }, andamento.map { it.usciteCent / 100f },
                    andamento.map { Formati.mesiBrevi[it.mese.monthValue - 1] })
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Punto(C.Verde); Text(tr(" Income   ", " Entrate   "), fontSize = 12.sp, color = C.Tenue); Punto(C.Rosa); Text(tr(" Expenses", " Uscite"), fontSize = 12.sp, color = C.Tenue)
                    Spacer(Modifier.weight(1f))
                    val medio = andamento.filter { it.entrateCent > 0 }.map { it.risparmioPerc }.average().takeIf { !it.isNaN() }?.toInt()
                    if (medio != null) Text(tr("Average savings $medio%", "Risparmio medio $medio%"), fontSize = 12.sp, color = C.Tenue)
                }
            }

            Sezione(tr("${Formati.mesi[oggi.monthValue - 1].replaceFirstChar { it.uppercase() }} spending", "Spese di ${Formati.mesi[oggi.monthValue - 1]}"), Icons.Filled.PieChart)
            if (cat.isEmpty()) Vuoto(Icons.Filled.PieChart, tr("No expenses recorded this month.", "Nessuna spesa registrata questo mese."))
            else Scheda {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(130.dp), contentAlignment = Alignment.Center) {
                        Ciambella(cat.map { it.second.toFloat() }, cat.map { C.spesa(it.first) }, Modifier.fillMaxSize(), 16f)
                        Text(Formati.euro(tot.usciteCent, true), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        cat.take(6).forEach { (c, v) ->
                            Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Punto(C.spesa(c)); Spacer(Modifier.width(6.dp))
                                Text(c.etichetta, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1)
                                Text(Formati.euro(v, true), fontSize = 12.sp, color = C.Tenue)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(tr("Month-end projection: ${Formati.euro(Report.proiezioneUscite(s.movimenti, oggi), true)}", "Proiezione a fine mese: ${Formati.euro(Report.proiezioneUscite(s.movimenti, oggi), true)}"), fontSize = 12.sp, color = C.Tenue)
            }

            Sezione(tr("Tasks completed this week", "Attività completate questa settimana"), Icons.Filled.TaskAlt)
            Scheda { GraficoBarre(fatte.map { it.toFloat() }, Formati.giorniBrevi, C.Blu, evidenzia = oggi.dayOfWeek.value - 1) }

            Sezione(tr("Assistant's tips", "Consigli dell'assistente"), Icons.Filled.Lightbulb)
            if (consigli.isEmpty()) Vuoto(Icons.Filled.Lightbulb, tr("All under control: no tips for now.", "Tutto sotto controllo: nessun consiglio per ora."))
            consigli.forEach { c ->
                val col = C.suggerimento(c.area)
                Scheda(Modifier.padding(bottom = 8.dp), padding = 12, bordo = col.copy(alpha = .4f)) {
                    Text(c.titolo, fontWeight = FontWeight.Bold, color = col, fontSize = 14.sp)
                    Text(c.testo, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun Kpi(titolo: String, valore: String, colore: Color, modifier: Modifier) {
    Scheda(modifier, padding = 12) {
        Text(titolo, fontSize = 12.sp, color = C.Tenue)
        Text(valore, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colore, maxLines = 1)
    }
}

@Composable
private fun Punto(c: Color) = Box(Modifier.size(9.dp).clip(CircleShape).background(c))
