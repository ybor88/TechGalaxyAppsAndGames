// CookForge — struttura dell'app: schede in basso, pagine sopra, avvisi. © Roberto Di Flumeri
package com.cookforge.app.ui

import com.cookforge.app.i18n.tr
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cookforge.app.ui.schermate.SchermataAccesso
import com.cookforge.app.ui.schermate.SchermataAnteprimaIa
import com.cookforge.app.ui.schermate.SchermataAutore
import com.cookforge.app.ui.schermate.SchermataCerca
import com.cookforge.app.ui.schermate.SchermataDettaglio
import com.cookforge.app.ui.schermate.SchermataEditor
import com.cookforge.app.ui.schermate.SchermataEsplora
import com.cookforge.app.ui.schermate.SchermataProfilo
import com.cookforge.app.ui.schermate.SchermataWeb

@Composable
fun Radice(vm: CookViewModel = viewModel()) {
    val avvisi = remember { SnackbarHostState() }
    LaunchedEffect(vm.avviso) {
        vm.avviso?.let { avvisi.showSnackbar(it); vm.avvisoLetto() }
    }
    BackHandler(enabled = vm.pila.size > 1 || vm.scheda != Scheda.ESPLORA) {
        if (!vm.indietro()) vm.vaiAScheda(Scheda.ESPLORA)
    }
    val pagina = vm.pagina
    Scaffold(
        containerColor = Colori.Sfondo,
        snackbarHost = { SnackbarHost(avvisi) },
        bottomBar = { if (pagina == Pagina.Schede) BarraSchede(vm) },
    ) { spazi ->
        Box(Modifier.fillMaxSize().padding(spazi)) {
            when (pagina) {
                Pagina.Schede -> when (vm.scheda) {
                    Scheda.ESPLORA -> SchermataEsplora(vm)
                    Scheda.CERCA -> SchermataCerca(vm)
                    Scheda.PROFILO -> SchermataProfilo(vm)
                }
                is Pagina.Dettaglio -> SchermataDettaglio(vm, pagina.id)
                is Pagina.Web -> SchermataWeb(vm, pagina.ricetta)
                Pagina.AnteprimaIa -> SchermataAnteprimaIa(vm)
                Pagina.Editor -> SchermataEditor(vm)
                is Pagina.Autore -> SchermataAutore(vm)
                Pagina.Accesso -> SchermataAccesso(vm)
            }
        }
    }
}

@Composable
private fun BarraSchede(vm: CookViewModel) {
    val colori = NavigationBarItemDefaults.colors(
        selectedIconColor = Colori.Arancio, selectedTextColor = Colori.Arancio, indicatorColor = Colori.ArancioChiaro,
        unselectedIconColor = Colori.TestoSoft, unselectedTextColor = Colori.TestoSoft,
    )
    NavigationBar(containerColor = Color.White) {
        NavigationBarItem(vm.scheda == Scheda.ESPLORA, { vm.vaiAScheda(Scheda.ESPLORA) }, { Icon(Icons.Rounded.Explore, null) }, label = { Text(tr("Explore", "Esplora")) }, colors = colori)
        NavigationBarItem(vm.scheda == Scheda.CERCA, { vm.vaiAScheda(Scheda.CERCA) }, { Icon(Icons.Rounded.Kitchen, null) }, label = { Text(tr("I have", "Ho in casa")) }, colors = colori)
        NavigationBarItem(false, { vm.nuovaRicetta() }, { Icon(Icons.Rounded.AddCircle, null) }, label = { Text(tr("Publish", "Pubblica")) }, colors = colori)
        NavigationBarItem(vm.scheda == Scheda.PROFILO, { vm.vaiAScheda(Scheda.PROFILO) }, { Icon(Icons.Rounded.Person, null) }, label = { Text(tr("Profile", "Profilo")) }, colors = colori)
    }
}
