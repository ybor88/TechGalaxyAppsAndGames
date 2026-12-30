// PayRecap — © Roberto Di Flumeri
package com.payrecap.app.ui

import com.payrecap.app.dominio.etichettaUnita
import com.payrecap.app.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payrecap.app.dominio.Cedolino
import com.payrecap.app.dominio.ParserCedolino
import com.payrecap.app.dominio.nomeMese
import java.util.Locale

/** Stato modificabile del modulo: un testo per campo. */
private class Modulo(c: Cedolino) {
    private fun n(v: Double?) = mutableStateOf(v?.let { if (it % 1.0 == 0.0) "%.0f".format(Locale.ITALY, it) else "%.2f".format(Locale.ITALY, it) } ?: "")
    private fun t(v: String?) = mutableStateOf(v ?: "")

    val mese = mutableStateOf(c.mese)
    val anno = mutableStateOf(c.anno.toString())
    val aggiuntiva = mutableStateOf(c.aggiuntiva)
    val azienda = t(c.azienda)
    val lordo = n(c.lordo); val netto = n(c.netto); val imponibile = n(c.imponibileFiscale)
    val irpef = n(c.irpef); val addReg = n(c.addizionaleRegionale); val addCom = n(c.addizionaleComunale); val contributi = n(c.contributiPrevidenziali)
    val tipo = t(c.tipoContratto); val ccnl = t(c.ccnl); val livello = t(c.livello); val scadenza = t(c.scadenza)
    val ferieMat = n(c.ferieMaturate); val ferieGod = n(c.ferieGodute); val ferieRes = n(c.ferieResidue); val unitaFerie = mutableStateOf(c.unitaFerie)
    val rolMat = n(c.rolMaturati); val rolGod = n(c.rolGoduti); val rolRes = n(c.rolResidui); val unitaRol = mutableStateOf(c.unitaRol)
    val strEff = n(c.straordinarioEffettuate); val strPag = n(c.straordinarioPagate); val strAcc = n(c.straordinarioAccantonate); val banca = n(c.bancaOreResidua)

    private fun MutableState<String>.num() = value.trim().takeIf { it.isNotEmpty() }?.let { ParserCedolino.parseNumero(it) }
    private fun MutableState<String>.txt() = value.trim().takeIf { it.isNotEmpty() }

    fun annoValido() = anno.value.toIntOrNull()?.let { it in 1990..2100 } == true

    fun applica(base: Cedolino) = base.copy(
        mese = mese.value, anno = anno.value.toInt(), aggiuntiva = aggiuntiva.value, azienda = azienda.txt(),
        lordo = lordo.num(), netto = netto.num(), imponibileFiscale = imponibile.num(),
        irpef = irpef.num(), addizionaleRegionale = addReg.num(), addizionaleComunale = addCom.num(), contributiPrevidenziali = contributi.num(),
        tipoContratto = tipo.txt(), ccnl = ccnl.txt(), livello = livello.txt(), scadenza = scadenza.txt(),
        ferieMaturate = ferieMat.num(), ferieGodute = ferieGod.num(), ferieResidue = ferieRes.num(), unitaFerie = unitaFerie.value,
        rolMaturati = rolMat.num(), rolGoduti = rolGod.num(), rolResidui = rolRes.num(), unitaRol = unitaRol.value,
        straordinarioEffettuate = strEff.num(), straordinarioPagate = strPag.num(), straordinarioAccantonate = strAcc.num(), bancaOreResidua = banca.num(),
    )
}

@Composable
fun SchermataRevisione(stato: StatoCaricamento.Revisione, onAnnulla: () -> Unit, onSalva: (Cedolino) -> Unit) {
    val m = remember(stato) { Modulo(stato.bozza) }
    var mostraTesto by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Colori.Sfondo).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onAnnulla) { Icon(Icons.Filled.Close, tr("Cancel", "Annulla")) }
            Text(if (stato.nuovo) tr("Check the data read", "Controlla i dati letti") else tr("Correct the payslip", "Correggi il cedolino"), fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (stato.riconosciuti != null && stato.totali != null) {
                item {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Colori.BluChiaro).padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, null, tint = Colori.Blu, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Recognised ${stato.riconosciuti} of ${stato.totali} fields", "Riconosciuti ${stato.riconosciuti} campi su ${stato.totali}"), fontWeight = FontWeight.SemiBold, color = Colori.Navy)
                        }
                        BarraProgresso(stato.riconosciuti / stato.totali.toFloat(), Colori.Blu, Modifier.fillMaxWidth().padding(vertical = 8.dp))
                        Text(
                            (stato.metodo?.let { tr("Reading: $it. ", "Lettura: $it. ") } ?: "") +
                                (if (stato.nonDovuti.isEmpty()) "" else tr("${stato.nonDovuti.joinToString(", ")}: not in this extra month's payslip, so left empty. ", "${stato.nonDovuti.joinToString(", ")}: in questa mensilità aggiuntiva non ci sono, quindi restano vuote. ")) +
                                if (stato.mancanti.isEmpty()) tr("Check the values before saving anyway.", "Controlla comunque i valori prima di salvare.")
                                else tr("Not found: ${stato.mancanti.joinToString(", ")}. You can fill them in by hand if they're in the payslip.", "Non trovati: ${stato.mancanti.joinToString(", ")}. Puoi completarli a mano se presenti nel cedolino.") +
                                    if (stato.mancanti.size >= 4 && stato.metodo?.contains("OCR") == true) tr(" The image may be too small or blurry: the original PDF reads better.", " L'immagine forse è piccola o sfocata: con il PDF originale si legge meglio.") else "",
                            fontSize = 12.sp, color = Colori.TestoSecondario, lineHeight = 16.sp,
                        )
                    }
                }
            }

            item {
                Scheda(titolo = tr("Period: ${nomeMese(m.mese.value)} ${m.anno.value}", "Periodo: ${nomeMese(m.mese.value)} ${m.anno.value}")) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..12).forEach { i ->
                            FilterChip(selected = m.mese.value == i, onClick = { m.mese.value = i }, label = { Text(nomeMese(i).take(3)) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Campo(tr("Year", "Anno"), m.anno, Modifier.width(120.dp), numerico = true)
                        Spacer(Modifier.width(12.dp))
                        Checkbox(checked = m.aggiuntiva.value, onCheckedChange = { m.aggiuntiva.value = it })
                        Text(tr("Extra month's pay (13th/14th)", "Mensilità aggiuntiva (13ª/14ª)"), fontSize = 13.sp)
                    }
                    Campo(tr("Company", "Azienda"), m.azienda)
                }
            }
            item {
                Scheda(titolo = tr("Amounts (€)", "Importi (€)")) {
                    Coppia({ Campo(tr("Gross", "Lordo"), m.lordo, it, true) }, { Campo(tr("Net", "Netto"), m.netto, it, true) })
                    Campo(tr("Taxable income", "Imponibile fiscale"), m.imponibile, numerico = true)
                }
            }
            item {
                Scheda(titolo = tr("Taxes and contributions (€)", "Tasse e contributi (€)")) {
                    Coppia({ Campo("IRPEF", m.irpef, it, true) }, { Campo(tr("Contributions", "Contributi"), m.contributi, it, true) })
                    Coppia({ Campo(tr("Regional surcharge", "Add. regionale"), m.addReg, it, true) }, { Campo(tr("Municipal surcharge", "Add. comunale"), m.addCom, it, true) })
                }
            }
            item {
                Scheda(titolo = tr("Contract", "Contratto")) {
                    Campo(tr("Contract type", "Tipo contratto"), m.tipo)
                    Campo("CCNL", m.ccnl)
                    Coppia({ Campo(tr("Level", "Livello"), m.livello, it) }, { Campo(tr("End date dd/mm/yyyy", "Scadenza gg/mm/aaaa"), m.scadenza, it) })
                }
            }
            item {
                Scheda(titolo = tr("Holidays", "Ferie")) {
                    Unita(m.unitaFerie)
                    Tripla(m.ferieMat, m.ferieGod, m.ferieRes)
                }
            }
            item {
                Scheda(titolo = tr("ROL / Leave", "ROL / Permessi")) {
                    Unita(m.unitaRol)
                    Tripla(m.rolMat, m.rolGod, m.rolRes)
                }
            }
            item {
                Scheda(titolo = tr("Overtime (hours)", "Straordinario (ore)")) {
                    Coppia({ Campo(tr("Worked", "Effettuate"), m.strEff, it, true) }, { Campo(tr("Paid", "Pagate"), m.strPag, it, true) })
                    Coppia({ Campo(tr("Banked", "Accantonate"), m.strAcc, it, true) }, { Campo(tr("Remaining hour bank", "Banca ore residua"), m.banca, it, true) })
                }
            }
            if (!stato.bozza.testoEstratto.isNullOrBlank()) {
                item {
                    Scheda(titolo = tr("Text read from the document", "Testo letto dal documento"), azione = {
                        TextButton(onClick = { mostraTesto = !mostraTesto }) { Text(if (mostraTesto) tr("Hide", "Nascondi") else tr("Show", "Mostra")) }
                    }) {
                        if (mostraTesto) {
                            Text(stato.bozza.testoEstratto!!.take(6000), fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 13.sp,
                                modifier = Modifier.horizontalScroll(rememberScrollState()))
                        } else {
                            Text(tr("Useful to check what was recognised.", "Utile per verificare cosa è stato riconosciuto."), fontSize = 12.sp, color = Colori.TestoSecondario)
                        }
                    }
                }
            }
        }
        Button(
            onClick = { onSalva(m.applica(stato.bozza)) },
            enabled = m.annoValido(),
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Filled.Check, null); Spacer(Modifier.width(8.dp)); Text(tr("Save summary", "Salva riepilogo"), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Campo(etichetta: String, stato: MutableState<String>, modifier: Modifier = Modifier.fillMaxWidth(), numerico: Boolean = false) {
    OutlinedTextField(
        value = stato.value,
        onValueChange = { stato.value = it },
        label = { Text(etichetta, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = if (numerico) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        modifier = modifier.padding(vertical = 3.dp),
    )
}

@Composable
private fun Coppia(a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        a(Modifier.weight(1f))
        b(Modifier.weight(1f))
    }
}

@Composable
private fun Tripla(mat: MutableState<String>, god: MutableState<String>, res: MutableState<String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Campo(tr("Accrued", "Maturati"), mat, Modifier.weight(1f), true)
        Campo(tr("Taken", "Goduti"), god, Modifier.weight(1f), true)
        Campo(tr("Remaining", "Residui"), res, Modifier.weight(1f), true)
    }
}

@Composable
private fun Unita(stato: MutableState<String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Unit:", "Unità:"), fontSize = 13.sp, color = Colori.TestoSecondario)
        listOf(Cedolino.UNITA_GIORNI, Cedolino.UNITA_ORE).forEach { u ->
            FilterChip(selected = stato.value == u, onClick = { stato.value = u }, label = { Text(etichettaUnita(u)) })
        }
    }
    Spacer(Modifier.height(4.dp))
}
