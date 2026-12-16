// CookForge — "Ho in casa": ingredienti scritti, dalla foto del frigo o dal codice a barre; risultati community, web e IA. © Roberto Di Flumeri
package com.cookforge.app.ui.schermate

import com.cookforge.app.i18n.etichettaTag
import com.cookforge.app.i18n.tr
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.cookforge.app.dati.Immagini
import com.cookforge.app.dati.RicettaWeb
import com.cookforge.app.ui.Colori
import com.cookforge.app.ui.CookViewModel
import com.cookforge.app.ui.Pagina
import com.cookforge.app.ui.componenti.Caricamento
import com.cookforge.app.ui.componenti.CardRicetta
import com.cookforge.app.ui.componenti.Etichetta
import com.cookforge.app.ui.componenti.Firma
import com.cookforge.app.ui.componenti.ImmagineWeb
import com.cookforge.app.ui.componenti.Titoletto
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import java.io.File

private val PREFERENZE = listOf("vegetariana", "vegana", "veloce", "senza glutine", "light", "economica")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchermataCerca(vm: CookViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var testo by remember { mutableStateOf("") }

    fun foto(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            val jpeg = Immagini.jpeg(context, uri, lato = 1024, qualita = 80)
            if (jpeg == null) vm.mostra(tr("I can't read the photo.", "Non riesco a leggere la foto.")) else vm.ingredientiDaFoto(jpeg)
        }
    }
    val uriScatto = remember { uriFotoTemporanea(context) }
    val scatta = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) foto(uriScatto) }
    val galleria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { foto(it) }

    fun scansiona() {
        val opzioni = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
            .enableAutoZoom().build()
        GmsBarcodeScanning.getClient(context, opzioni).startScan()
            .addOnSuccessListener { b -> b.rawValue?.let { vm.codiceLetto(it) } }
            .addOnFailureListener { vm.mostra(tr("The scanner is not available: update Google Play Services or type the ingredient.", "Lo scanner non è disponibile: aggiorna Google Play Services o scrivi l'ingrediente.")) }
    }

    fun aggiungi() {
        if (testo.isNotBlank()) { vm.aggiungiIngredienti(testo); testo = "" }
    }

    LazyColumn(Modifier.fillMaxSize(), state = vm.listaCerca, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        item {
            Text(tr("What do you have at home?", "Cosa hai in casa?"), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 8.dp))
            Text(tr("Add your ingredients: I search the community recipes and the web and, if you want, I create one with AI.", "Aggiungi gli ingredienti: cerco tra le ricette della community, sul web e, se vuoi, ne creo una con l'IA."), color = Colori.TestoSoft)
            OutlinedTextField(
                testo, { testo = it }, Modifier.fillMaxWidth().padding(top = 12.dp),
                placeholder = { Text(tr("e.g. zucchini, eggs, parmesan", "es. zucchine, uova, parmigiano")) },
                trailingIcon = { IconButton(onClick = { aggiungi() }, enabled = testo.isNotBlank()) { Icon(Icons.Rounded.Add, tr("Add", "Aggiungi"), tint = Colori.Arancio) } },
                singleLine = true, shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { aggiungi() }),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, unfocusedBorderColor = Colori.Bordo),
            )
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BottoneStrumento(Icons.Rounded.PhotoCamera, tr("Fridge photo", "Foto frigo"), Modifier.weight(1f), vm.fotoInCorso) { scatta.launch(uriScatto) }
                BottoneStrumento(Icons.Rounded.PhotoLibrary, tr("Gallery", "Galleria"), Modifier.weight(1f), false) {
                    galleria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                BottoneStrumento(Icons.Rounded.QrCodeScanner, tr("Barcode", "Codice"), Modifier.weight(1f), false) { scansiona() }
            }
            if (vm.fotoInCorso) Text(tr("AI is looking at the photo…", "L'IA sta guardando la foto…"), color = Colori.Viola, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))

            if (vm.ingredienti.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Your ingredients", "I tuoi ingredienti"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.svuotaIngredienti() }) { Text(tr("Clear", "Svuota")) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    vm.ingredienti.forEach { i ->
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(Colori.VerdeChiaro).padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(i, color = Color(0xFF166534), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            IconButton(onClick = { vm.togliIngrediente(i) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, tr("Remove $i", "Togli $i"), tint = Color(0xFF166534), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Text(tr("Preferences (for AI)", "Preferenze (per l'IA)"), color = Colori.TestoSoft, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PREFERENZE.forEach { p ->
                        val scelta = p in vm.preferenze
                        FilterChip(
                            scelta, { vm.preferenze = if (scelta) vm.preferenze - p else vm.preferenze + p }, { Text(etichettaTag(p)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Colori.ArancioChiaro, selectedLabelColor = Color(0xFF9A3412)),
                        )
                    }
                }
                Button(
                    onClick = { vm.cercaPerIngredienti() }, enabled = !vm.cercando,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp), shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Search, null); Spacer(Modifier.size(8.dp)); Text(tr("Find recipes", "Trova ricette"))
                }
            }
        }

        if (vm.cercando) item { Caricamento(tr("Searching the community and the web…", "Cerco nella community e sul web…")) }

        vm.community?.let { lista ->
            item { Titoletto(tr("From the AIForge community", "Dalla community AIForge")) }
            if (lista.isEmpty()) item { Text(vm.erroreRicerca ?: tr("No community recipe with these ingredients. Publish yours!", "Nessuna ricetta della community con questi ingredienti. Pubblica la tua!"), color = Colori.TestoSoft) }
            items(lista, key = { "c" + it.id }) { r ->
                CardRicetta(r) { vm.apri(Pagina.Dettaglio(r.id)) }
                Spacer(Modifier.height(10.dp))
            }
        }

        if (vm.community != null || vm.web != null) {
            item { CardIa(vm) }
        }

        vm.web?.let { lista ->
            item { Titoletto(tr("From the web", "Dal web")) }
            if (lista.isEmpty()) item { Text(tr("No recipe found in the web archive.", "Nessuna ricetta trovata nell'archivio web."), color = Colori.TestoSoft) }
            items(lista, key = { it.id }) { w ->
                CardWeb(w) { vm.apri(Pagina.Web(w)) }
                Spacer(Modifier.height(10.dp))
            }
            if (vm.linkGoogle.isNotBlank()) item {
                val uri = LocalUriHandler.current
                OutlinedButton(onClick = { runCatching { uri.openUri(vm.linkGoogle) } }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Language, null); Spacer(Modifier.size(8.dp)); Text(tr("Search more recipes on Google", "Cerca altre ricette su Google"))
                }
            }
        }
        item { Firma() }
    }

    vm.prodotto?.let { p ->
        var nome by remember(p.codice) { mutableStateOf(p.ingrediente.ifBlank { p.nome }) }
        AlertDialog(
            onDismissRequest = { vm.prodotto = null },
            title = { Text(tr("Product found", "Prodotto trovato")) },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ImmagineWeb(p.immagine, Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)))
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(p.nome.ifBlank { tr("Product ${p.codice}", "Prodotto ${p.codice}") }, fontWeight = FontWeight.Bold)
                            Text(listOf(p.marca, p.quantita).filter { it.isNotBlank() }.joinToString(" · "), color = Colori.TestoSoft, fontSize = 13.sp)
                        }
                    }
                    OutlinedTextField(nome, { nome = it }, Modifier.fillMaxWidth().padding(top = 12.dp), label = { Text(tr("Ingredient to add", "Ingrediente da aggiungere")) }, singleLine = true)
                    Text(tr("Data: Open Food Facts", "Dati: Open Food Facts"), color = Colori.TestoSoft, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                }
            },
            confirmButton = { Button(onClick = { vm.aggiungiProdotto(nome) }, enabled = nome.isNotBlank()) { Text(tr("Add and search", "Aggiungi e cerca")) } },
            dismissButton = { TextButton(onClick = { vm.prodotto = null }) { Text(tr("Cancel", "Annulla")) } },
        )
    }
}

@Composable
private fun BottoneStrumento(icona: androidx.compose.ui.graphics.vector.ImageVector, testo: String, modifier: Modifier, occupato: Boolean, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).border(1.dp, Colori.Bordo, RoundedCornerShape(16.dp))
            .clickable(enabled = !occupato, onClick = onClick).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (occupato) CircularProgressIndicator(Modifier.size(24.dp), color = Colori.Viola, strokeWidth = 2.dp)
        else Icon(icona, null, tint = Colori.Arancio)
        Text(testo, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp), maxLines = 1)
    }
}

@Composable
private fun CardIa(vm: CookViewModel) {
    Column(
        Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(20.dp)).background(Colori.ViolaChiaro).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = Colori.Viola)
            Text(tr("Nothing you like?", "Niente che ti convince?"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 8.dp))
        }
        Text(tr("AI creates a recipe with what you have. If you like it, edit it and publish it as yours.", "L'IA crea una ricetta con quello che hai. Se ti piace, la modifichi e la pubblichi come tua."), color = Colori.TestoSoft, modifier = Modifier.padding(top = 4.dp))
        Button(
            onClick = { vm.creaConIa() }, enabled = !vm.iaInCorso, modifier = Modifier.padding(top = 10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Colori.Viola),
        ) {
            if (vm.iaInCorso) { CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp); Spacer(Modifier.size(8.dp)); Text(tr("The chef is thinking…", "Lo chef sta pensando…")) }
            else Text(tr("Create a recipe with AI", "Crea una ricetta con l'IA"))
        }
    }
}

@Composable
private fun CardWeb(w: RicettaWeb, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
            .border(1.dp, Colori.Bordo, RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ImmagineWeb(w.foto, Modifier.size(80.dp).clip(RoundedCornerShape(14.dp)), w.titolo)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(w.titolo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(tr("Source: ${w.fonteNome}", "Fonte: ${w.fonteNome}"), color = Colori.TestoSoft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Etichetta(tr("${w.ingredienti.size} ingredients", "${w.ingredienti.size} ingredienti"), Colori.BluChiaro, Colori.Blu)
                if (w.zona.isNotBlank()) Etichetta(w.zona)
            }
        }
    }
}

private fun uriFotoTemporanea(context: Context): Uri {
    val cartella = File(context.cacheDir, "foto").apply { mkdirs() }
    return FileProvider.getUriForFile(context, "${context.packageName}.foto", File(cartella, "frigo.jpg"))
}
