// Copyright © Roberto Di Flumeri
package com.techgalaxy.tilefusion.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techgalaxy.tilefusion.R
import com.techgalaxy.tilefusion.data.ScoreEntry
import com.techgalaxy.tilefusion.data.Store

@Composable
fun MenuScreen(
    store: Store,
    ctrl: GameController,
    onPlay: (daily: Boolean, resume: Boolean) -> Unit,
    onLeaderboard: () -> Unit,
    onHowTo: () -> Unit,
) {
    val pulse by rememberInfiniteTransition(label = "logo").animateFloat(
        1f, 1.05f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "pulse",
    )
    val hasClassic = ctrl.hasSaved(daily = false)
    val hasDaily = ctrl.hasSaved(daily = true)
    val done = store.dailyDone()
    val streak = store.dailyStreak()
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LanguageSwitch(Modifier.align(Alignment.End))
        Image(
            painterResource(R.drawable.img_icon), contentDescription = null,
            modifier = Modifier.size(130.dp).graphicsLayer { scaleX = pulse; scaleY = pulse },
        )
        Image(painterResource(R.drawable.img_title), contentDescription = "Tile Fusion", modifier = Modifier.width(250.dp))
        Text(
            tr("A simple, strategic and irresistibly addictive puzzle!", "Un puzzle semplice, strategico e irresistibilmente coinvolgente!"),
            color = Palette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🏆 Record: ", color = Palette.textDim, fontSize = 15.sp)
            Text(formatScore(store.best), color = Palette.gold, fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
        if (store.bonus > 0) Text(
            tr("🎁 Extra power-ups for your next game: +${store.bonus} of each kind", "🎁 Aiuti extra per la prossima partita: +${store.bonus} di ogni tipo"),
            color = Color(0xFF6BF2B2), fontSize = 14.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        if (hasClassic) {
            PillButton(tr("Continue", "Continua"), subtitle = tr("Resume your saved game", "Riprendi la partita salvata")) { onPlay(false, true) }
            PillButton(tr("New game", "Nuova partita"), colors = listOf(Color(0xFFB388FF), Color(0xFF6A1B9A))) { onPlay(false, false) }
        } else {
            PillButton(tr("Play", "Gioca")) { onPlay(false, false) }
        }
        PillButton(
            tr("⭐ Daily challenge", "⭐ Sfida del giorno"),
            subtitle = buildString {
                append(if (done) tr("Completed today ✓", "Completata oggi ✓") else tr("Reach the ${formatTile(Store.todayTarget())} tile", "Raggiungi la tile ${formatTile(Store.todayTarget())}"))
                if (streak > 0) append(tr(" · $streak-day streak", " · serie di $streak giorni"))
            },
            colors = listOf(Color(0xFFFF6FB0), Color(0xFFC2185B)),
        ) { onPlay(true, hasDaily) }
        PillButton(tr("🏆 Leaderboard", "🏆 Classifica"), colors = listOf(Color(0xFF4FC3F7), Color(0xFF1565C0))) { onLeaderboard() }
        PillButton(tr("How to play", "Come si gioca"), colors = listOf(Color(0xFF6BF2B2), Color(0xFF00897B))) { onHowTo() }
        Text(tr("Android game · works offline too", "Gioco per Android · funziona anche offline"), color = Palette.textDim, fontSize = 13.sp)
        Footer()
    }
}

/** Switch lingua IT / EN (come nell'app AIForge): la scelta resta salvata sul telefono. */
@Composable
private fun LanguageSwitch(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color(0x33FFFFFF)).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf("it" to "🇮🇹 IT", "en" to "🇬🇧 EN").forEach { (code, label) ->
            val selected = L10n.lang == code
            Text(
                label,
                color = if (selected) Color(0xFF1A1033) else Palette.text,
                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(if (selected) Palette.gold else Color.Transparent)
                    .clickable { L10n.set(context, code) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun LeaderboardScreen(store: Store, onBack: () -> Unit, onShare: (String) -> Unit) {
    BackHandler(onBack = onBack)
    val list = store.leaderboard()
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TopBack(tr("Leaderboard", "Classifica"), onBack)
        Text(tr("Your 10 best scores on this phone.", "I tuoi 10 migliori punteggi su questo telefono."), color = Palette.textDim, fontSize = 14.sp)
        if (list.isEmpty()) {
            Panel(Modifier.fillMaxWidth()) {
                Text(tr("No finished games yet: play and climb the leaderboard!", "Ancora nessuna partita conclusa: gioca e scala la classifica!"), color = Palette.text, fontSize = 15.sp)
            }
        }
        list.forEachIndexed { i, e -> ScoreRow(i + 1, e) }
        if (list.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            PillButton(tr("Challenge a friend", "Sfida un amico"), subtitle = tr("Share your record", "Condividi il tuo record"), colors = listOf(Color(0xFF6BF2B2), Color(0xFF00897B))) {
                onShare(shareText(list.first().score, list.maxOf { it.maxTile }))
            }
        }
        Footer(Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun ScoreRow(rank: Int, e: ScoreEntry) {
    Panel(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when (rank) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> "$rank." },
                color = Palette.text, fontSize = 22.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(44.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(formatScore(e.score), color = Palette.text, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text(e.date.split("-").reversed().joinToString("/") + if (e.daily) tr(" · daily challenge", " · sfida del giorno") else "", color = Palette.textDim, fontSize = 12.sp)
            }
            TileView(e.maxTile, 40.dp)
        }
    }
}

@Composable
fun HowToScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TopBack(tr("How to play", "Come si gioca"), onBack)
        Panel(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("🎯 How the game works", "🎯 La logica del gioco"), color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text(
                    tr(
                        "Drag your finger over adjacent tiles with the same number (diagonals too) and lift it: " +
                            "they merge into a higher tile. Get the highest score you can and climb the leaderboard!",
                        "Trascina il dito su tile vicine con lo stesso numero (anche in diagonale) e alza il dito: " +
                            "si uniscono in una tile più alta. Ottieni il punteggio più alto possibile e scala la classifica!",
                    ),
                    color = Palette.text, fontSize = 15.sp,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TileView(2, 48.dp); Text("+", color = Palette.text, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    TileView(2, 48.dp); Text("=", color = Palette.text, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    TileView(4, 48.dp)
                }
                Text(
                    tr(
                        "Longer chains are worth more: 4 tiles of 2 become an 8, 8 tiles of 2 a 16. " +
                            "The new tile appears where you lift your finger; the others fall and new ones drop from the top.",
                        "Catene più lunghe valgono di più: 4 tile da 2 diventano un 8, 8 tile da 2 un 16. " +
                            "La tile nuova nasce dove alzi il dito; le altre cadono e dall'alto ne arrivano di nuove.",
                    ),
                    color = Palette.textDim, fontSize = 14.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2L, 4L, 8L, 16L, 32L, 64L).forEach { TileView(it, 40.dp) }
                }
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("🧰 Power-ups (3 per game)", "🧰 Aiuti (3 a partita)"), color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text(tr("💣 Bomb: blows up a tile and the 8 around it.", "💣 Bomba: fa esplodere una tile e le 8 intorno."), color = Palette.text, fontSize = 15.sp)
                Text(tr("🔀 Shuffle: reshuffles the whole board.", "🔀 Mescola: rimescola tutto il tabellone."), color = Palette.text, fontSize = 15.sp)
                Text(tr("🔨 Hammer: breaks a single tile.", "🔨 Martello: rompe una sola tile."), color = Palette.text, fontSize = 15.sp)
                Text(tr("When there are no matching adjacent tiles left and you are out of power-ups, the game ends.", "Quando non ci sono più tile uguali vicine e hai finito gli aiuti, la partita finisce."), color = Palette.textDim, fontSize = 14.sp)
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("⭐ Daily challenge", "⭐ Sfida del giorno"), color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text(
                    tr(
                        "Every day a new board and a tile to reach. Make it and you win +1 power-up of each kind " +
                            "for your next game. Play it every day to extend your streak!",
                        "Ogni giorno un tabellone nuovo e una tile da raggiungere. Se ce la fai vinci +1 aiuto di ogni tipo " +
                            "per la prossima partita. Giocala tutti i giorni per allungare la serie!",
                    ),
                    color = Palette.text, fontSize = 15.sp,
                )
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("📱 On your phone", "📱 Sul tuo telefono"), color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text(
                    tr(
                        "No internet needed: record, leaderboard and current game stay saved on your phone. " +
                            "You can leave whenever you want and resume from the menu.",
                        "Non serve internet: record, classifica e partita in corso restano salvati sul telefono. " +
                            "Puoi uscire quando vuoi e riprendere dal menu.",
                    ),
                    color = Palette.text, fontSize = 15.sp,
                )
            }
        }
        Footer(Modifier.padding(top = 8.dp))
    }
}
