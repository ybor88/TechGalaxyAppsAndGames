// LifeHub AI — Documenti e scadenze: CIE, SPID, bollette, assicurazioni, revisioni con promemoria automatici. © Roberto Di Flumeri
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifehub.ai.dominio.*
import com.lifehub.ai.ui.AppViewModel
import com.lifehub.ai.ui.C
import com.lifehub.ai.ui.componenti.*
import java.time.LocalDate
import com.lifehub.ai.i18n.tr

fun coloreStato(s: StatoScadenza) = when (s) {
    StatoScadenza.SCADUTO -> C.Rosso; StatoScadenza.IN_SCADENZA -> C.Arancio; StatoScadenza.VALIDO -> C.Verde; StatoScadenza.SENZA_SCADENZA -> C.Tenue
}

fun iconaDocumento(t: TipoDocumento) = when (t) {
    TipoDocumento.CIE, TipoDocumento.PASSAPORTO -> Icons.Filled.Badge; TipoDocumento.PATENTE -> Icons.Filled.DirectionsCar
    TipoDocumento.SPID -> Icons.Filled.Key; TipoDocumento.TESSERA_SANITARIA -> Icons.Filled.HealthAndSafety; TipoDocumento.BOLLETTA -> Icons.Filled.Bolt
    TipoDocumento.ASSICURAZIONE -> Icons.Filled.Shield; TipoDocumento.REVISIONE -> Icons.Filled.Build; TipoDocumento.BOLLO -> Icons.Filled.Receipt
    TipoDocumento.CONTRATTO -> Icons.Filled.Description; TipoDocumento.ALTRO -> Icons.Filled.Folder
}

@Composable
fun DocumentiSchermata(vm: AppViewModel, indietro: () -> Unit) {
    val oggi by vm.oggi.collectAsState()
    val documenti by vm.documenti.collectAsState()
    var modifica by remember { mutableStateOf<Documento?>(null) }
    val urgenti = Scadenze.daGestire(documenti, oggi)
    val altri = documenti.filter { it !in urgenti }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 90.dp)) {
            item { BarraTitolo(tr("Documents and deadlines", "Documenti e scadenze"), tr("${documenti.size} documents · automatic reminders", "${documenti.size} documenti · promemoria automatici"), indietro) }
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    if (documenti.isEmpty()) Vuoto(Icons.Filled.Description, tr("Add your ID card, SPID, driving licence, insurance, car inspection or bills: I'll warn you before they expire.", "Aggiungi carta d'identità, SPID, patente, assicurazione, revisione o bollette: ti avviso prima che scadano."))
                    else {
                        val scaduti = urgenti.count { Scadenze.stato(it, oggi) == StatoScadenza.SCADUTO }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Contatore(tr("Expired", "Scaduti"), scaduti, C.Rosso, Modifier.weight(1f))
                            Contatore(tr("Expiring", "In scadenza"), urgenti.size - scaduti, C.Arancio, Modifier.weight(1f))
                            Contatore(tr("Up to date", "In regola"), documenti.count { Scadenze.stato(it, oggi) == StatoScadenza.VALIDO }, C.Verde, Modifier.weight(1f))
                        }
                    }
                    if (urgenti.isNotEmpty()) Sezione(tr("To handle", "Da gestire"), Icons.Filled.Warning)
                }
            }
            items(urgenti, key = { it.id }) { d -> RigaDocumento(d, oggi) { modifica = d } }
            if (altri.isNotEmpty()) item { Box(Modifier.padding(horizontal = 16.dp)) { Sezione(tr("All documents", "Tutti i documenti"), Icons.Filled.Folder) } }
            items(altri, key = { it.id }) { d -> RigaDocumento(d, oggi) { modifica = d } }
        }
        FloatingActionButton({ modifica = Documento(nome = "", tipo = TipoDocumento.CIE) }, Modifier.align(Alignment.BottomEnd).padding(18.dp),
            containerColor = C.Indaco, contentColor = Color.White) { Icon(Icons.Filled.Add, tr("New document", "Nuovo documento")) }
    }
    modifica?.let { d ->
        ModuloDocumento(d, onSalva = { vm.salva(it); modifica = null }, onChiudi = { modifica = null }, onElimina = if (d.id != 0L) ({ vm.elimina(d); modifica = null }) else null)
    }
}

@Composable
private fun Contatore(titolo: String, n: Int, colore: Color, modifier: Modifier) {
    Scheda(modifier, padding = 12) {
        Text(n.toString(), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = colore)
        Text(titolo, fontSize = 12.sp, color = C.Tenue)
    }
}

@Composable
private fun RigaDocumento(d: Documento, oggi: LocalDate, onClick: () -> Unit) {
    val stato = Scadenze.stato(d, oggi)
    val col = coloreStato(stato)
    Scheda(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), padding = 12, onClick = onClick, bordo = if (stato == StatoScadenza.SCADUTO || stato == StatoScadenza.IN_SCADENZA) col.copy(alpha = .5f) else C.Bordo) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconaTonda(iconaDocumento(d.tipo), col, 40)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(d.nome, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val dettagli = listOfNotNull(d.tipo.etichetta, d.scadenza?.let { Formati.dataBreve(LocalDate.ofEpochDay(it)) }, d.importoCent?.let { Formati.euro(it) })
                Text(dettagli.joinToString(" · "), fontSize = 12.sp, color = C.Tenue, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                Etichetta(stato.etichetta, col)
                if (d.scadenza != null) Text(Scadenze.descrizione(d, oggi), fontSize = 11.sp, color = C.Tenue, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}

@Composable
private fun ModuloDocumento(iniziale: Documento, onSalva: (Documento) -> Unit, onChiudi: () -> Unit, onElimina: (() -> Unit)?) {
    var nome by remember { mutableStateOf(iniziale.nome) }
    var tipo by remember { mutableStateOf(iniziale.tipo) }
    var scadenza by remember { mutableStateOf(iniziale.scadenza?.let { LocalDate.ofEpochDay(it) }) }
    var preavviso by remember { mutableStateOf(iniziale.preavvisoGiorni.toString()) }
    var numero by remember { mutableStateOf(iniziale.numero ?: "") }
    var importo by remember { mutableStateOf(testoImporto(iniziale.importoCent)) }
    var note by remember { mutableStateOf(iniziale.note ?: "") }
    Modulo(if (iniziale.id == 0L) tr("New document", "Nuovo documento") else tr("Edit document", "Modifica documento"), salvabile = nome.isNotBlank() || iniziale.id == 0L, onChiudi = onChiudi, onElimina = onElimina, onSalva = {
        onSalva(iniziale.copy(nome = nome.trim().ifBlank { tipo.etichetta }, tipo = tipo, scadenza = scadenza?.toEpochDay(),
            preavvisoGiorni = preavviso.toIntOrNull()?.coerceIn(0, 365) ?: tipo.preavvisoTipico, numero = numero.trim().ifBlank { null },
            importoCent = centesimiDa(importo), note = note.trim().ifBlank { null }))
    }) {
        Selettore(tr("Type", "Tipo"), TipoDocumento.entries, tipo, { it.etichetta }) {
            if (preavviso == tipo.preavvisoTipico.toString()) preavviso = it.preavvisoTipico.toString()
            tipo = it
        }
        Campo(nome, { nome = it }, tr("Name", "Nome"), segnaposto = tipo.etichetta)
        CampoData(tr("Due date", "Scadenza"), scadenza, { scadenza = it }, facoltativa = true)
        Campo(preavviso, { preavviso = it.filter(Char::isDigit).take(3) }, tr("Warn me days before", "Avvisami giorni prima"), numerico = true)
        Campo(numero, { numero = it }, tr("Number / code (optional)", "Numero / codice (facoltativo)"))
        if (tipo == TipoDocumento.BOLLETTA || tipo == TipoDocumento.ASSICURAZIONE || tipo == TipoDocumento.BOLLO || tipo == TipoDocumento.CONTRATTO || tipo == TipoDocumento.ALTRO)
            Campo(importo, { importo = it }, tr("Amount (€)", "Importo (€)"), numerico = true)
        Campo(note, { note = it }, tr("Notes", "Note"), righe = 2)
        Text(tr("You'll get a notification in the morning summary when the document enters its notice period.", "Riceverai una notifica nel riepilogo del mattino quando il documento entra nel periodo di preavviso."), fontSize = 12.sp, color = C.Tenue)
    }
}
