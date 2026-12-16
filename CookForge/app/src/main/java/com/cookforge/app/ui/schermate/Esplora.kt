// CookForge — Esplora: classifica della settimana, ultime ricette, ricerca per nome o categoria. © Roberto Di Flumeri
package com.cookforge.app.ui.schermate

import com.cookforge.app.i18n.LanguageSwitch
import com.cookforge.app.i18n.etichettaTag
import com.cookforge.app.i18n.tr
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cookforge.app.R
import com.cookforge.app.dati.Ricetta
import com.cookforge.app.ui.Colori
import com.cookforge.app.ui.CookViewModel
import com.cookforge.app.ui.Pagina
import com.cookforge.app.ui.Scheda
import com.cookforge.app.ui.componenti.Caricamento
import com.cookforge.app.ui.componenti.CardRicetta
import com.cookforge.app.ui.componenti.Etichetta
import com.cookforge.app.ui.componenti.Firma
import com.cookforge.app.ui.componenti.ImmagineWeb
import com.cookforge.app.ui.componenti.Titoletto
import com.cookforge.app.ui.componenti.Vuoto

private val CATEGORIE = listOf("veloce", "vegetariana", "primo", "secondo", "dolce", "economica", "vegana", "senza glutine")

@Composable
fun SchermataEsplora(vm: CookViewModel) {
    LazyColumn(Modifier.fillMaxSize(), state = vm.listaEsplora, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                Image(painterResource(R.drawable.ic_launcher_fg), "CookForge", Modifier.size(54.dp))
                Column(Modifier.padding(start = 6.dp)) {
                    Text("CookForge", style = MaterialTheme.typography.headlineMedium, color = Colori.Blu)
                    Text("Scan. Cook. Share.", color = Colori.Arancio, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.weight(1f))
                LanguageSwitch(
                    accent = Colori.Arancio, onAccent = Color.White, textColor = Colori.Blu, background = Colori.BluChiaro,
                )
            }
            OutlinedTextField(
                vm.testoRicerca, { vm.testoRicerca = it },
                Modifier.fillMaxWidth().padding(top = 12.dp),
                placeholder = { Text(tr("Search for a recipe or an ingredient", "Cerca una ricetta o un ingrediente")) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = { if (vm.testoRicerca.isNotEmpty()) IconButton(onClick = { vm.chiudiRicercaTesto() }) { Icon(Icons.Rounded.Close, tr("Clear", "Cancella")) } },
                singleLine = true, shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.cercaTesto() }),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, unfocusedBorderColor = Colori.Bordo),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                items(CATEGORIE) { c ->
                    Text(
                        etichettaTag(c), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Colori.Blu,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Colori.BluChiaro).clickable { vm.cercaTag(c) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }

        val risultati = vm.risultatiTesto
        if (risultati != null) {
            item { Titoletto(tr("Results for \"${vm.testoRicerca}\"", "Risultati per \"${vm.testoRicerca}\"")) }
            if (risultati.isEmpty()) item { Vuoto(tr("No recipe found. Try with the ingredients you have at home.", "Nessuna ricetta trovata. Prova con gli ingredienti che hai in casa."), tr("Search by ingredients", "Cerca per ingredienti")) { vm.vaiAScheda(Scheda.CERCA) } }
            items(risultati, key = { "t" + it.id }) { r ->
                CardRicetta(r) { vm.apri(Pagina.Dettaglio(r.id)) }
                Spacer(Modifier.height(10.dp))
            }
            item { Firma() }
            return@LazyColumn
        }

        item { BannerIngredienti { vm.vaiAScheda(Scheda.CERCA) } }

        if (vm.caricaHome && vm.settimana.isEmpty() && vm.recenti.isEmpty()) {
            item { Caricamento(tr("Loading community recipes…", "Carico le ricette della community…")) }
        } else if (vm.erroreHome != null && vm.recenti.isEmpty()) {
            item { Vuoto(vm.erroreHome!!, tr("Try again", "Riprova")) { vm.caricaHome() } }
        } else if (vm.recenti.isEmpty()) {
            item { Vuoto(tr("No recipes yet: publish the first one and top the leaderboard!", "Ancora nessuna ricetta: pubblica la prima e finisci in cima alla classifica!"), tr("Publish a recipe", "Pubblica una ricetta")) { vm.nuovaRicetta() } }
        } else {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = Colori.Arancio)
                    Titoletto(tr("Most cooked this week", "Le più cucinate della settimana"), Modifier.padding(start = 6.dp))
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(vm.settimana, key = { _, r -> "s" + r.id }) { i, r -> CardClassifica(r, i + 1) { vm.apri(Pagina.Dettaglio(r.id)) } }
                }
                Titoletto(tr("Latest recipes", "Ultime ricette"))
            }
            items(vm.recenti, key = { "r" + it.id }) { r ->
                CardRicetta(r) { vm.apri(Pagina.Dettaglio(r.id)) }
                Spacer(Modifier.height(10.dp))
            }
        }
        item { Firma() }
    }
}

@Composable
private fun BannerIngredienti(onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(22.dp))
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Colori.Arancio, Color(0xFFFB923C))))
            .clickable(onClick = onClick).padding(18.dp),
    ) {
        Text(tr("What's in your fridge?", "Cosa hai in frigo?"), color = Color.White, style = MaterialTheme.typography.titleLarge)
        Text(tr("Type your ingredients, take a photo of the fridge or scan a barcode: I'll find you a recipe.", "Scrivi gli ingredienti, fotografa il frigo o scansiona un codice a barre: ti trovo la ricetta."), color = Color.White, modifier = Modifier.padding(top = 4.dp))
        Button(
            onClick = onClick, modifier = Modifier.padding(top = 12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Colori.Arancio),
        ) { Text(tr("Start", "Inizia")) }
    }
}

@Composable
private fun CardClassifica(r: Ricetta, posizione: Int, onClick: () -> Unit) {
    Column(
        Modifier.width(168.dp).clip(RoundedCornerShape(18.dp)).background(Color.White)
            .border(1.dp, Colori.Bordo, RoundedCornerShape(18.dp)).clickable(onClick = onClick),
    ) {
        androidx.compose.foundation.layout.Box {
            ImmagineWeb(r.foto, Modifier.fillMaxWidth().height(112.dp), r.titolo)
            Text(
                "#$posizione", color = Color.White, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(8.dp).clip(RoundedCornerShape(8.dp)).background(Colori.Arancio).padding(horizontal = 7.dp, vertical = 1.dp),
            )
        }
        Column(Modifier.padding(10.dp)) {
            Text(r.titolo, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.height(40.dp), fontSize = 14.sp, lineHeight = 18.sp)
            Text(tr("by ${r.autore.nome}", "di ${r.autore.nome}"), color = Colori.TestoSoft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Etichetta(tr("🔥 ${r.cucinataSettimana ?: 0} this week", "🔥 ${r.cucinataSettimana ?: 0} questa settimana"))
        }
    }
}
