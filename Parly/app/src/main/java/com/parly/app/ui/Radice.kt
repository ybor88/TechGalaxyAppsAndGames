// Parly — navigazione tra le schermate. © Roberto Di Flumeri
package com.parly.app.ui

import com.parly.app.i18n.tr
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.parly.app.ui.schermate.SchermataBenvenuto
import com.parly.app.ui.schermate.SchermataChiamata
import com.parly.app.ui.schermate.SchermataHome
import com.parly.app.ui.schermate.SchermataParole
import com.parly.app.ui.schermate.SchermataProfilo
import com.parly.app.ui.schermate.SchermataRiepilogo

@Composable
fun Radice(vm: ParlyViewModel = viewModel()) {
    val stato by vm.stato.collectAsState()

    when (stato.schermata) {
        Schermata.BENVENUTO -> SchermataBenvenuto(stato.impostazioni) { vm.completaBenvenuto(it) }
        Schermata.CHIAMATA -> {
            BackHandler { vm.termina() }
            SchermataChiamata(stato, vm)
        }
        Schermata.RIEPILOGO -> {
            BackHandler { vm.vai(Schermata.HOME) }
            SchermataRiepilogo(stato, vm)
        }
        else -> {
            if (stato.schermata != Schermata.HOME) BackHandler { vm.vai(Schermata.HOME) }
            Scaffold(
                containerColor = Colori.Sfondo,
                bottomBar = {
                    NavigationBar(containerColor = Color.White) {
                        val colori = NavigationBarItemDefaults.colors(
                            selectedIconColor = Colori.Blu, selectedTextColor = Colori.Blu,
                            indicatorColor = Colori.Celeste, unselectedIconColor = Colori.TestoSoft, unselectedTextColor = Colori.TestoSoft,
                        )
                        NavigationBarItem(
                            selected = stato.schermata == Schermata.HOME, onClick = { vm.vai(Schermata.HOME) },
                            icon = { Icon(Icons.Rounded.Home, null) }, label = { Text(tr("Talk", "Parla")) }, colors = colori,
                        )
                        NavigationBarItem(
                            selected = stato.schermata == Schermata.PAROLE, onClick = { vm.vai(Schermata.PAROLE) },
                            icon = {
                                BadgedBox(badge = {
                                    if (stato.daRipassare.isNotEmpty()) Badge(containerColor = Colori.Arancio) { Text("${stato.daRipassare.size}") }
                                }) { Icon(Icons.Rounded.Style, null) }
                            },
                            label = { Text(tr("Words", "Parole")) }, colors = colori,
                        )
                        NavigationBarItem(
                            selected = stato.schermata == Schermata.PROFILO, onClick = { vm.vai(Schermata.PROFILO) },
                            icon = { Icon(Icons.Rounded.Person, null) }, label = { Text(tr("Profile", "Profilo")) }, colors = colori,
                        )
                    }
                },
            ) { pad ->
                Box(Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad).imePadding()) {
                    when (stato.schermata) {
                        Schermata.PAROLE -> SchermataParole(stato, vm)
                        Schermata.PROFILO -> SchermataProfilo(stato, vm)
                        else -> SchermataHome(stato, vm)
                    }
                }
            }
        }
    }
}
