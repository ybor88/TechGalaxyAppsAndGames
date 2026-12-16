// CookForge — scrittura di una ricetta: titolo, foto, ingredienti con quantità, passaggi, tempo, difficoltà, tag. © Roberto Di Flumeri
package com.cookforge.app.ui.schermate

import com.cookforge.app.i18n.etichettaTag
import com.cookforge.app.i18n.tr
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cookforge.app.dati.Immagini
import com.cookforge.app.dati.Ingrediente
import com.cookforge.app.dati.Lettore
import com.cookforge.app.ui.Colori
import com.cookforge.app.ui.CookViewModel
import com.cookforge.app.ui.componenti.BarraIndietro
import com.cookforge.app.ui.componenti.ImmagineWeb
import kotlinx.coroutines.launch

private val TAG = listOf("vegetariana", "vegana", "veloce", "senza glutine", "senza lattosio", "primo", "secondo", "contorno", "dolce", "antipasto", "colazione", "economica", "light", "pesce", "carne", "bambini")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchermataEditor(vm: CookViewModel) {
    val b = vm.bozza
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scegliFoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val jpeg = Immagini.jpeg(context, uri, lato = 1600, qualita = 85)
            if (jpeg == null) vm.mostra(tr("I can't read the photo.", "Non riesco a leggere la foto.")) else vm.fotoNuova = jpeg
        }
    }
    val anteprima = remember(vm.fotoNuova) { vm.fotoNuova?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val campo = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, unfocusedBorderColor = Colori.Bordo)

    Column(Modifier.fillMaxSize()) {
        BarraIndietro(if (b.id == null) tr("New recipe", "Nuova ricetta") else tr("Edit recipe", "Modifica ricetta"), { vm.indietro() })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 16.dp)) {
            if (b.conIa) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Colori.ViolaChiaro).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Colori.Viola, modifier = Modifier.size(18.dp))
                    Text(tr("Created with the help of AI: this will stay shown. Review it and make it yours!", "Nata con l'aiuto dell'IA: resterà indicato. Rivedila e falla tua!"), color = Color(0xFF4C1D95), fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
            if (b.fonteUrl.isNotBlank()) {
                Text(
                    tr("Inspired by ${b.fonteNome.ifBlank { b.fonteUrl }}: write the title and method in your own words, the source stays credited.", "Ispirata a ${b.fonteNome.ifBlank { b.fonteUrl }}: scrivi titolo e procedimento con parole tue, la fonte resta indicata."),
                    color = Colori.Blu, fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(Colori.BluChiaro).padding(10.dp),
                )
            }

            // foto
            Box(
                Modifier.fillMaxWidth().padding(top = 12.dp).height(190.dp).clip(RoundedCornerShape(18.dp)).background(Colori.ArancioChiaro)
                    .clickable { scegliFoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center,
            ) {
                when {
                    anteprima != null -> Image(anteprima, tr("Photo", "Foto"), Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    b.fotoAttuale != null -> ImmagineWeb(b.fotoAttuale, Modifier.fillMaxSize())
                    else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.AddAPhoto, null, tint = Colori.Arancio, modifier = Modifier.size(36.dp))
                        Text(tr("Add a photo of the dish", "Aggiungi una foto del piatto"), color = Color(0xFF9A3412), fontWeight = FontWeight.Bold)
                    }
                }
            }

            OutlinedTextField(
                b.titolo, { vm.bozza = b.copy(titolo = it.take(140)) }, Modifier.fillMaxWidth().padding(top = 12.dp),
                label = { Text(tr("Title", "Titolo")) }, singleLine = true, colors = campo,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            OutlinedTextField(
                b.intro, { vm.bozza = b.copy(intro = it.take(600)) }, Modifier.fillMaxWidth().padding(top = 8.dp),
                label = { Text(tr("Introduction (optional)", "Presentazione (facoltativa)")) }, maxLines = 4, colors = campo,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    if (b.minuti == 0) "" else b.minuti.toString(), { vm.bozza = b.copy(minuti = it.filter(Char::isDigit).take(4).toIntOrNull() ?: 0) },
                    Modifier.weight(1f), label = { Text(tr("Minutes", "Minuti")) }, singleLine = true, colors = campo,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    if (b.porzioni == 0) "" else b.porzioni.toString(), { vm.bozza = b.copy(porzioni = it.filter(Char::isDigit).take(2).toIntOrNull() ?: 0) },
                    Modifier.weight(1f), label = { Text(tr("Servings", "Porzioni")) }, singleLine = true, colors = campo,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
            Text(tr("Difficulty", "Difficoltà"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Lettore.DIFFICOLTA.forEach { d ->
                    FilterChip(b.difficolta == d, { vm.bozza = b.copy(difficolta = d) }, { Text(etichettaTag(d)) }, colors = chip())
                }
            }

            Text(tr("Ingredients", "Ingredienti"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 14.dp))
            b.ingredienti.forEachIndexed { i, ing ->
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        ing.nome, { v -> vm.bozza = b.copy(ingredienti = b.ingredienti.toMutableList().also { it[i] = ing.copy(nome = v.take(80)) }) },
                        Modifier.weight(1.6f), placeholder = { Text("ingrediente") }, singleLine = true, colors = campo,
                    )
                    Spacer(Modifier.size(6.dp))
                    OutlinedTextField(
                        ing.quantita, { v -> vm.bozza = b.copy(ingredienti = b.ingredienti.toMutableList().also { it[i] = ing.copy(quantita = v.take(40)) }) },
                        Modifier.weight(1f), placeholder = { Text("200 g") }, singleLine = true, colors = campo,
                    )
                    IconButton(onClick = { vm.bozza = b.copy(ingredienti = (b.ingredienti - ing).ifEmpty { listOf(Ingrediente("")) }) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, tr("Remove", "Togli"), tint = Colori.TestoSoft)
                    }
                }
            }
            TextButton(onClick = { vm.bozza = b.copy(ingredienti = b.ingredienti + Ingrediente("")) }, enabled = b.ingredienti.size < 40) {
                Icon(Icons.Rounded.Add, null); Text(tr("Add ingredient", "Aggiungi ingrediente"))
            }

            Text(tr("Method", "Preparazione"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            b.passaggi.forEachIndexed { i, p ->
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.Top) {
                    Text("${i + 1}.", fontWeight = FontWeight.Bold, color = Colori.Arancio, modifier = Modifier.padding(top = 16.dp, end = 6.dp))
                    OutlinedTextField(
                        p, { v -> vm.bozza = b.copy(passaggi = b.passaggi.toMutableList().also { it[i] = v.take(1200) }) },
                        Modifier.weight(1f), placeholder = { Text(tr("Describe the step", "Descrivi il passaggio")) }, minLines = 2, maxLines = 6, colors = campo,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    IconButton(onClick = { vm.bozza = b.copy(passaggi = b.passaggi.toMutableList().also { it.removeAt(i) }.ifEmpty { listOf("") }) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, tr("Remove", "Togli"), tint = Colori.TestoSoft)
                    }
                }
            }
            TextButton(onClick = { vm.bozza = b.copy(passaggi = b.passaggi + "") }, enabled = b.passaggi.size < 30) {
                Icon(Icons.Rounded.Add, null); Text(tr("Add step", "Aggiungi passaggio"))
            }

            Text("Tag", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TAG.forEach { t ->
                    val scelto = t in b.tag
                    FilterChip(scelto, { vm.bozza = b.copy(tag = if (scelto) b.tag - t else b.tag + t) }, { Text(etichettaTag(t)) }, colors = chip())
                }
            }

            Button(
                onClick = { vm.pubblica() }, enabled = !vm.pubblicando,
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 24.dp).height(54.dp), shape = RoundedCornerShape(16.dp),
            ) {
                if (vm.pubblicando) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                else Text(if (b.id == null) tr("Publish to the community", "Pubblica nella community") else tr("Save changes", "Salva le modifiche"))
            }
        }
    }
}

@Composable
private fun chip() = FilterChipDefaults.filterChipColors(selectedContainerColor = Colori.ArancioChiaro, selectedLabelColor = Color(0xFF9A3412))
