// CookForge — profilo: accesso con l'account AIForge, le mie ricette, i preferiti, la pagina di un autore. © Roberto Di Flumeri
package com.cookforge.app.ui.schermate

import com.cookforge.app.i18n.tr
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cookforge.app.R
import com.cookforge.app.dati.Api
import com.cookforge.app.ui.Colori
import com.cookforge.app.ui.CookViewModel
import com.cookforge.app.ui.Pagina
import com.cookforge.app.ui.componenti.Avatar
import com.cookforge.app.ui.componenti.BarraIndietro
import com.cookforge.app.ui.componenti.Caricamento
import com.cookforge.app.ui.componenti.CardRicetta
import com.cookforge.app.ui.componenti.Firma
import com.cookforge.app.ui.componenti.Vuoto

@Composable
fun SchermataProfilo(vm: CookViewModel) {
    val u = vm.utente
    if (u == null) {
        ModuloAccesso(vm)
        return
    }
    LaunchedEffect(u.id) { if (vm.mie == null) vm.caricaMie() }
    var scheda by remember { mutableIntStateOf(0) }
    val uri = LocalUriHandler.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(u.avatar, u.nome, 58.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(u.nome, style = MaterialTheme.typography.headlineMedium)
                    Text(tr("AIForge account · ${u.email}", "Account AIForge · ${u.email}"), color = Colori.TestoSoft, fontSize = 13.sp)
                }
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.apri(Pagina.Autore(u.id)) }) { Text(tr("My public profile", "Il mio profilo pubblico")) }
                TextButton(onClick = { vm.esci() }) { Text(tr("Log out", "Esci"), color = Colori.Rosso) }
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                listOf(tr("My recipes", "Le mie ricette"), tr("Favourites", "Preferiti")).forEachIndexed { i, t ->
                    SegmentedButton(scheda == i, { scheda = i }, SegmentedButtonDefaults.itemShape(i, 2)) { Text(t) }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        val lista = if (scheda == 0) vm.mie else vm.preferite
        when {
            lista == null && vm.erroreMie != null -> item { Vuoto(vm.erroreMie!!, tr("Try again", "Riprova")) { vm.caricaMie() } }
            lista == null -> item { Caricamento() }
            lista.isEmpty() && scheda == 0 -> item { Vuoto(tr("You haven't published any recipes yet.", "Non hai ancora pubblicato ricette."), tr("Publish your first", "Pubblica la prima")) { vm.nuovaRicetta() } }
            lista.isEmpty() -> item { Vuoto(tr("Save the recipes you like: you'll find them here.", "Salva le ricette che ti piacciono: le ritrovi qui.")) }
            else -> items(lista, key = { "p$scheda-" + it.id }) { r ->
                CardRicetta(r) { vm.apri(Pagina.Dettaglio(r.id)) }
                Spacer(Modifier.height(10.dp))
            }
        }
        item {
            TextButton(onClick = { runCatching { uri.openUri(Api.SERVER + "/cookforge") } }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text(tr("The leaderboard on the AIForge website", "La classifica sul sito AIForge"))
            }
            Firma()
        }
    }
}

/** Pagina "Accedi" aperta quando un'azione richiede l'account (like, pubblica, commenta…). */
@Composable
fun SchermataAccesso(vm: CookViewModel) {
    Column(Modifier.fillMaxSize()) {
        BarraIndietro(tr("Log in to CookForge", "Accedi a CookForge"), { vm.indietro() })
        ModuloAccesso(vm)
    }
}

@Composable
private fun ModuloAccesso(vm: CookViewModel) {
    var registrazione by remember { mutableStateOf(false) }
    var nome by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val uri = LocalUriHandler.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(R.drawable.cookforge_logo), "CookForge", Modifier.size(170.dp))
        Text(
            if (registrazione) tr("Create your free account", "Crea il tuo account gratuito") else tr("Log in with your AIForge account", "Accedi con il tuo account AIForge"),
            style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center,
        )
        Text(
            tr("With an account you publish recipes, like, save favourites and comment. It is the same account as the aiforge-community.it website.", "Con un account pubblichi ricette, metti like, salvi i preferiti e commenti. È lo stesso account del sito aiforge-community.it."),
            color = Colori.TestoSoft, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp),
        )
        if (registrazione) {
            OutlinedTextField(nome, { nome = it }, Modifier.fillMaxWidth().padding(top = 14.dp), label = { Text(tr("Name", "Nome")) }, singleLine = true)
        }
        OutlinedTextField(
            email, { email = it.trim() }, Modifier.fillMaxWidth().padding(top = 10.dp), label = { Text("Email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        OutlinedTextField(
            password, { password = it }, Modifier.fillMaxWidth().padding(top = 10.dp), label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        vm.erroreAccesso?.let { Text(it, color = Colori.Rosso, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp)) }
        Button(
            onClick = { if (registrazione) vm.registrati(nome, email, password) else vm.accedi(email, password) },
            enabled = !vm.accessoInCorso && email.contains('@') && password.length >= 6 && (!registrazione || nome.trim().length >= 2),
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(52.dp), shape = RoundedCornerShape(16.dp),
        ) {
            if (vm.accessoInCorso) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            else Text(if (registrazione) tr("Create account", "Crea account") else tr("Log in", "Accedi"))
        }
        if (registrazione) {
            Text(
                tr("By creating an account you accept the AIForge terms and privacy policy.", "Creando l'account accetti i termini e la privacy di AIForge."), color = Colori.TestoSoft, fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row {
                TextButton(onClick = { runCatching { uri.openUri(Api.SERVER + "/terms") } }) { Text(tr("Terms", "Termini")) }
                TextButton(onClick = { runCatching { uri.openUri(Api.SERVER + "/privacy") } }) { Text("Privacy") }
            }
        } else {
            TextButton(onClick = { runCatching { uri.openUri(Api.SERVER + "/forgot-password") } }) { Text(tr("Forgot your password?", "Password dimenticata?")) }
        }
        TextButton(onClick = { registrazione = !registrazione; vm.erroreAccesso = null }) {
            Text(if (registrazione) tr("Already have an account? Log in", "Hai già un account? Accedi") else tr("No account? Sign up for free", "Non hai un account? Registrati gratis"))
        }
        Firma()
    }
}

@Composable
fun SchermataAutore(vm: CookViewModel) {
    val a = vm.autore
    Column(Modifier.fillMaxSize()) {
        BarraIndietro(a?.autore?.nome ?: tr("Author", "Autore"), { vm.indietro() })
        if (a == null) { Caricamento(); return@Column }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Avatar(a.autore.avatar, a.autore.nome, 80.dp)
                    Text(a.autore.nome, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 8.dp))
                    if (a.bio.isNotBlank()) Text(a.bio, color = Colori.TestoSoft, textAlign = TextAlign.Center)
                    Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Numero("${a.ricette.size}", "ricette")
                        Numero("${a.like}", tr("likes", "mi piace"))
                        Numero("${a.cucinate}", tr("times cooked", "volte cucinate"))
                    }
                }
            }
            if (a.ricette.isEmpty()) item { Vuoto(tr("No recipes published.", "Nessuna ricetta pubblicata.")) }
            items(a.ricette, key = { "a" + it.id }) { r ->
                CardRicetta(r) { vm.apri(Pagina.Dettaglio(r.id)) }
                Spacer(Modifier.height(10.dp))
            }
            item { Firma() }
        }
    }
}

@Composable
private fun Numero(n: String, etichetta: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(n, style = MaterialTheme.typography.titleLarge, color = Colori.Arancio)
        Text(etichetta, color = Colori.TestoSoft, fontSize = 12.sp)
    }
}
