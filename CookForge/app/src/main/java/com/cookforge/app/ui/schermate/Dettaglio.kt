// CookForge — dettaglio: ricetta della community, anteprima dal web, ricetta proposta dall'IA. © Roberto Di Flumeri
package com.cookforge.app.ui.schermate

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cookforge.app.dati.Ingrediente
import com.cookforge.app.dati.RicettaWeb
import com.cookforge.app.ui.Colori
import com.cookforge.app.ui.CookViewModel
import com.cookforge.app.ui.Pagina
import com.cookforge.app.ui.componenti.Avatar
import com.cookforge.app.ui.componenti.BarraIndietro
import com.cookforge.app.ui.componenti.Caricamento
import com.cookforge.app.ui.componenti.Dato
import com.cookforge.app.ui.componenti.Etichetta
import com.cookforge.app.ui.componenti.Firma
import com.cookforge.app.ui.componenti.ImmagineWeb
import com.cookforge.app.ui.componenti.Titoletto
import com.cookforge.app.ui.componenti.Vuoto

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchermataDettaglio(vm: CookViewModel, id: Int) {
    val r = vm.ricetta?.takeIf { it.id == id }
    val context = LocalContext.current
    var conferma by remember { mutableStateOf(false) }
    var commento by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        BarraIndietro(r?.titolo ?: "Ricetta", { vm.indietro() }) {
            if (r != null) {
                IconButton(onClick = {
                    val i = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, "${r.titolo} — ricetta di ${r.autore.nome} su CookForge\n${r.url}")
                    context.startActivity(Intent.createChooser(i, "Condividi la ricetta"))
                }) { Icon(Icons.Rounded.Share, "Condividi") }
                if (r.mia) {
                    IconButton(onClick = { vm.modifica(r) }) { Icon(Icons.Rounded.Edit, "Modifica") }
                    IconButton(onClick = { conferma = true }) { Icon(Icons.Rounded.Delete, "Elimina") }
                }
            }
        }
        when {
            r == null && vm.caricaRicetta -> Caricamento()
            r == null -> Vuoto(vm.erroreRicetta ?: "Ricetta non disponibile.", "Riprova") { vm.caricaRicetta(id) }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    ImmagineWeb(r.foto, Modifier.fillMaxWidth().height(240.dp), r.titolo)
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Text(r.titolo, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 14.dp))
                        Row(
                            Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).clickable { vm.apri(Pagina.Autore(r.autore.id)) }.padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(r.autore.avatar, r.autore.nome, 30.dp)
                            Text("di ${r.autore.nome}", fontWeight = FontWeight.Bold, color = Colori.Blu, modifier = Modifier.padding(start = 8.dp))
                        }
                        if (r.intro.isNotBlank()) Text(r.intro, modifier = Modifier.padding(top = 10.dp))
                        Fatti(r.minuti, r.porzioni, r.difficolta)
                        if (r.tag.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                            r.tag.forEach { Etichetta(it, Colori.BluChiaro, Colori.Blu) }
                        }
                        if (r.conIa) NotaIa("Ricetta nata con l'aiuto dell'IA e rivista da ${r.autore.nome}.")

                        // azioni della community
                        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { vm.piace() }, modifier = Modifier.weight(1f)) {
                                Icon(if (r.piace) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = Colori.Rosso)
                                Spacer(Modifier.size(6.dp)); Text("${r.like}")
                            }
                            OutlinedButton(onClick = { vm.preferita() }, modifier = Modifier.weight(1f)) {
                                Icon(if (r.preferita) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, null, tint = Colori.Blu)
                                Spacer(Modifier.size(6.dp)); Text(if (r.preferita) "Salvata" else "Salva")
                            }
                        }
                        Button(
                            onClick = { vm.cucinata() }, enabled = !r.cucinataOggi,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(50.dp), shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, null); Spacer(Modifier.size(8.dp))
                            Text(if (r.cucinataOggi) "Cucinata oggi · ${r.cucinata} in tutto" else "L'ho cucinata! (${r.cucinata})")
                        }
                    }
                }
                ingredientiEPassaggi(r.ingredienti, r.passaggi)
                if (r.fonteUrl.isNotBlank()) item { LinkFonte("Ispirata a: ${r.fonteNome.ifBlank { r.fonteUrl }}", r.fonteUrl) }

                item { Column(Modifier.padding(horizontal = 16.dp)) { Titoletto("Commenti (${vm.commenti.size})") } }
                item {
                    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            commento, { commento = it }, Modifier.weight(1f), placeholder = { Text("Com'è venuta? Un consiglio?") },
                            maxLines = 4, shape = RoundedCornerShape(16.dp),
                        )
                        IconButton(onClick = { vm.commenta(commento) { commento = "" } }, enabled = commento.trim().length >= 2) {
                            Icon(Icons.AutoMirrored.Rounded.Send, "Invia", tint = Colori.Arancio)
                        }
                    }
                }
                items(vm.commenti, key = { "k" + it.id }) { c ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Avatar(c.autore.avatar, c.autore.nome, 32.dp)
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(c.autore.nome, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(c.testo)
                        }
                        val mio = vm.utente?.id == c.autore.id || r.mia
                        if (mio) IconButton(onClick = { vm.eliminaCommento(c) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Delete, "Elimina commento", tint = Colori.TestoSoft, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                item { Firma() }
            }
        }
    }
    if (conferma && r != null) {
        AlertDialog(
            onDismissRequest = { conferma = false },
            title = { Text("Eliminare la ricetta?") },
            text = { Text("\"${r.titolo}\" sparisce dalla community, con like e commenti. Non si può annullare.") },
            confirmButton = { TextButton(onClick = { conferma = false; vm.eliminaRicetta() }) { Text("Elimina", color = Colori.Rosso) } },
            dismissButton = { TextButton(onClick = { conferma = false }) { Text("Annulla") } },
        )
    }
}

/** Ricetta dal web: solo anteprima. Il procedimento si legge sulla fonte (diritto d'autore). */
@Composable
fun SchermataWeb(vm: CookViewModel, w: RicettaWeb) {
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize()) {
        BarraIndietro(w.titolo, { vm.indietro() })
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                ImmagineWeb(w.foto, Modifier.fillMaxWidth().height(240.dp), w.titolo)
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Text(w.titolo, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 14.dp))
                    Text(listOf(w.categoria, w.zona).filter { it.isNotBlank() }.joinToString(" · "), color = Colori.TestoSoft)
                    Button(
                        onClick = { runCatching { uri.openUri(w.fonteUrl) } },
                        modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(50.dp), shape = RoundedCornerShape(16.dp),
                    ) { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null); Spacer(Modifier.size(8.dp)); Text("Leggi la preparazione su ${w.fonteNome}") }
                    Text(
                        "Questa è un'anteprima: il procedimento resta sul sito della fonte. Gli ingredienti possono essere in parte in inglese.",
                        color = Colori.TestoSoft, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            ingredientiEPassaggi(w.ingredienti, emptyList())
            item {
                Column(Modifier.padding(16.dp).clip(RoundedCornerShape(18.dp)).background(Colori.BluChiaro).padding(14.dp)) {
                    Text("L'hai rifatta a modo tuo?", style = MaterialTheme.typography.titleMedium, color = Colori.Blu)
                    Text("Scrivila con parole tue e pubblicala: la fonte resta indicata come ispirazione.", color = Colori.Blu, modifier = Modifier.padding(top = 4.dp))
                    OutlinedButton(onClick = { vm.ispiratiA(w) }, modifier = Modifier.padding(top = 8.dp)) { Text("Scrivi la tua versione") }
                }
            }
            item { Firma() }
        }
    }
}

/** Ricetta proposta dall'IA, prima di diventare una ricetta della community. */
@Composable
fun SchermataAnteprimaIa(vm: CookViewModel) {
    val b = vm.bozzaIa
    Column(Modifier.fillMaxSize()) {
        BarraIndietro("Ricetta dell'IA", { vm.indietro() })
        if (b == null) { Vuoto("Nessuna ricetta generata."); return@Column }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    NotaIa("Creata ora dall'IA con i tuoi ingredienti. Controlla dosi e cotture prima di cucinare.")
                    Text(b.titolo, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 12.dp))
                    if (b.intro.isNotBlank()) Text(b.intro, modifier = Modifier.padding(top = 6.dp))
                    Fatti(b.minuti, b.porzioni, b.difficolta)
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.usaBozzaIa() }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Colori.Viola)) {
                            Text("Modifica e pubblica")
                        }
                        OutlinedButton(onClick = { vm.creaConIa() }, enabled = !vm.iaInCorso, modifier = Modifier.weight(1f)) {
                            Text(if (vm.iaInCorso) "Ci penso…" else "Un'altra idea")
                        }
                    }
                }
            }
            ingredientiEPassaggi(b.ingredienti, b.passaggi)
            item { Firma() }
        }
    }
}

private fun LazyListScope.ingredientiEPassaggi(ingredienti: List<Ingrediente>, passaggi: List<String>) {
    if (ingredienti.isNotEmpty()) {
        item { Column(Modifier.padding(horizontal = 16.dp)) { Titoletto("Ingredienti") } }
        items(ingredienti) { i ->
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("•  " + i.nome, modifier = Modifier.weight(1f))
                    Text(i.quantita, fontWeight = FontWeight.Bold, color = Colori.TestoSoft)
                }
                HorizontalDivider(color = Colori.Bordo)
            }
        }
    }
    if (passaggi.isNotEmpty()) {
        item { Column(Modifier.padding(horizontal = 16.dp)) { Titoletto("Preparazione") } }
        itemsIndexed(passaggi) { n, p ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(
                    "${n + 1}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    modifier = Modifier.size(26.dp).clip(CircleShape).background(Colori.Arancio).padding(top = 3.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Text(p, modifier = Modifier.weight(1f).padding(start = 12.dp))
            }
        }
    }
}

@Composable
private fun Fatti(minuti: Int, porzioni: Int, difficolta: String) {
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        if (minuti > 0) Dato(Icons.Rounded.Schedule, "$minuti min", Colori.Arancio)
        if (porzioni > 0) Dato(Icons.Rounded.People, "$porzioni porzioni", Colori.Arancio)
        Dato(Icons.Rounded.SignalCellularAlt, difficolta, Colori.Arancio)
    }
}

@Composable
private fun NotaIa(testo: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(14.dp)).background(Colori.ViolaChiaro).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = Colori.Viola, modifier = Modifier.size(18.dp))
        Text(testo, color = Color(0xFF4C1D95), fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun LinkFonte(testo: String, url: String) {
    val uri = LocalUriHandler.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).clickable { runCatching { uri.openUri(url) } },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = Colori.Blu, modifier = Modifier.size(18.dp))
        Text(testo, color = Colori.Blu, modifier = Modifier.padding(start = 6.dp))
    }
}
