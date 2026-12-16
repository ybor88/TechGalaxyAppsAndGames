// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager

import com.techgalaxy.soccermanager.i18n.L10n
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techgalaxy.soccermanager.data.Career
import com.techgalaxy.soccermanager.data.Store
import com.techgalaxy.soccermanager.ui.Background
import com.techgalaxy.soccermanager.ui.Controller
import com.techgalaxy.soccermanager.ui.CreateScreen
import com.techgalaxy.soccermanager.ui.EventsPage
import com.techgalaxy.soccermanager.ui.HomeTab
import com.techgalaxy.soccermanager.ui.HowToPage
import com.techgalaxy.soccermanager.ui.InfoDialog
import com.techgalaxy.soccermanager.ui.MarketPage
import com.techgalaxy.soccermanager.ui.MatchPage
import com.techgalaxy.soccermanager.ui.MissionsPage
import com.techgalaxy.soccermanager.ui.MoreTab
import com.techgalaxy.soccermanager.ui.Page
import com.techgalaxy.soccermanager.ui.Pal
import com.techgalaxy.soccermanager.ui.PlayerDialog
import com.techgalaxy.soccermanager.ui.RivalsPage
import com.techgalaxy.soccermanager.ui.SquadTab
import com.techgalaxy.soccermanager.ui.Tab
import com.techgalaxy.soccermanager.ui.TablesTab
import com.techgalaxy.soccermanager.ui.TacticsTab
import com.techgalaxy.soccermanager.ui.TopHeader
import com.techgalaxy.soccermanager.ui.TrainingPage

class MainActivity : ComponentActivity() {
    private lateinit var ctl: Controller

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        L10n.init(applicationContext)
        ctl = Controller(Store(applicationContext))
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Background {
                    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                        val c = ctl.career
                        @Suppress("UNUSED_VARIABLE") val t = ctl.tick // ridisegna dopo ogni azione
                        if (c == null) CreateScreen(ctl) else {
                            BackHandler(enabled = ctl.page != Page.MAIN || ctl.tab != Tab.HOME) { ctl.back() }
                            Game(c)
                        }
                        ctl.toast?.let { InfoDialog("Soccer Manager Rivals", it) { ctl.toast = null } }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Nuovo giorno: missioni, sessioni di allenamento e sfide Rivals si rinnovano.
        ctl.career?.let { c -> ctl.act { ctl.refreshDay(c) } }
    }

    @Composable
    private fun Game(c: Career) {
        when (ctl.page) {
            Page.MAIN, Page.PLAYER -> Column(Modifier.fillMaxSize()) {
                TopHeader(c, ctl)
                Box(Modifier.weight(1f)) {
                    when (ctl.tab) {
                        Tab.HOME -> HomeTab(c, ctl)
                        Tab.SQUAD -> SquadTab(c, ctl)
                        Tab.TACTICS -> TacticsTab(c, ctl)
                        Tab.TABLES -> TablesTab(c)
                        Tab.MORE -> MoreTab(c, ctl)
                    }
                }
                BottomNav()
            }
            Page.MARKET -> MarketPage(c, ctl)
            Page.TRAINING -> TrainingPage(c, ctl)
            Page.MATCH -> MatchPage(c, ctl)
            Page.RIVALS -> RivalsPage(c, ctl)
            Page.EVENTS -> EventsPage(c, ctl)
            Page.MISSIONS -> MissionsPage(c, ctl)
            Page.HOWTO -> HowToPage(ctl)
        }
        if (ctl.selectedPlayer >= 0) PlayerDialog(c, ctl)
    }

    @Composable
    private fun BottomNav() {
        Row(Modifier.fillMaxWidth().background(Color(0xFF050D22)).padding(vertical = 6.dp)) {
            Tab.entries.forEach { t ->
                val sel = ctl.tab == t
                Column(
                    Modifier.weight(1f).clickable { ctl.tab = t },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(t.icon, fontSize = 20.sp, color = if (sel) Color.White else Color.White.copy(alpha = 0.5f))
                    Text(t.label, fontSize = 11.sp, color = if (sel) Pal.gold else Pal.sub, fontWeight = if (sel) FontWeight.Black else FontWeight.Normal)
                }
            }
        }
    }
}
