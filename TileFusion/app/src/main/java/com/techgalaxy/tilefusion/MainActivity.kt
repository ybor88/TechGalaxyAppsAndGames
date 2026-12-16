// Copyright © Roberto Di Flumeri
package com.techgalaxy.tilefusion

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.techgalaxy.tilefusion.data.Store
import com.techgalaxy.tilefusion.ui.GameBackground
import com.techgalaxy.tilefusion.ui.GameController
import com.techgalaxy.tilefusion.ui.GameScreen
import com.techgalaxy.tilefusion.ui.HowToScreen
import com.techgalaxy.tilefusion.ui.L10n
import com.techgalaxy.tilefusion.ui.tr
import com.techgalaxy.tilefusion.ui.LeaderboardScreen
import com.techgalaxy.tilefusion.ui.MenuScreen

private enum class Screen { MENU, GAME, LEADERBOARD, HOWTO }

class MainActivity : ComponentActivity() {
    private lateinit var controller: GameController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        L10n.init(applicationContext)
        val store = Store(applicationContext)
        controller = GameController(store)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var screen by rememberSaveable { mutableStateOf(Screen.MENU) }
                // Ricomposizione del menu quando si torna (record e partita salvata aggiornati).
                var menuKey by remember { mutableStateOf(0) }
                GameBackground {
                    when (screen) {
                        Screen.MENU -> androidx.compose.runtime.key(menuKey) {
                            MenuScreen(
                                store, controller,
                                onPlay = { daily, resume -> controller.start(daily, resume); screen = Screen.GAME },
                                onLeaderboard = { screen = Screen.LEADERBOARD },
                                onHowTo = { screen = Screen.HOWTO },
                            )
                        }
                        Screen.GAME -> if (controller.state == null) {
                            androidx.compose.runtime.LaunchedEffect(Unit) { screen = Screen.MENU }
                        } else {
                            GameScreen(controller, onMenu = { menuKey++; screen = Screen.MENU }, onShare = ::share)
                        }
                        Screen.LEADERBOARD -> LeaderboardScreen(store, onBack = { screen = Screen.MENU }, onShare = ::share)
                        Screen.HOWTO -> HowToScreen(onBack = { screen = Screen.MENU })
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // La partita in corso resta salvata anche se il telefono chiude l'app.
        controller.pauseForBackground()
    }

    private fun share(text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(send, tr("Challenge a friend", "Sfida un amico")))
    }
}
