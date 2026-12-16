// Copyright © Roberto Di Flumeri
package com.techgalaxy.tilefusion.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techgalaxy.tilefusion.game.CELLS
import com.techgalaxy.tilefusion.game.Engine
import com.techgalaxy.tilefusion.game.PowerUp
import com.techgalaxy.tilefusion.game.SIZE
import kotlin.math.hypot

@Composable
fun GameScreen(ctrl: GameController, onMenu: () -> Unit, onShare: (String) -> Unit) {
    val s = ctrl.state ?: return
    BackHandler { if (ctrl.over == null) ctrl.paused = !ctrl.paused }

    Box(Modifier.fillMaxSize().systemBarsPadding()) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopBar(score = s.score, best = ctrl.best, onPause = { ctrl.paused = true })
            Spacer(Modifier.height(10.dp))
            if (s.daily) DailyBanner(s.target, s.targetReached)
            ChainPreview(ctrl)
            Spacer(Modifier.height(6.dp))
            Board(ctrl)
            Text(
                ctrl.hint ?: tr("Drag your finger over matching adjacent tiles to merge them", "Trascina il dito su tile uguali vicine per unirle"),
                color = if (ctrl.hint != null) Palette.gold else Palette.textDim,
                fontSize = 14.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            )
            PowerUps(ctrl)
            Spacer(Modifier.weight(1f))
        }

        if (ctrl.paused) PauseDialog(
            onResume = { ctrl.paused = false },
            onRestart = { ctrl.finish(); ctrl.start(daily = s.daily, resume = false) },
            onMenu = { ctrl.leave(); onMenu() },
        )
        ctrl.over?.let { o ->
            GameOverDialog(
                o,
                onAgain = { ctrl.start(daily = o.daily, resume = false) },
                onShare = { onShare(shareText(o.score, o.maxTile)) },
                onMenu = onMenu,
            )
        }
        if (ctrl.dailyWon) DailyWonDialog(s.target) { ctrl.dailyWon = false }
    }
}

fun shareText(score: Long, maxTile: Long) =
    tr("I scored ${formatScore(score)} points in Tile Fusion, with the ${formatTile(maxTile)} tile! Can you beat me? 👑", "Ho fatto ${formatScore(score)} punti a Tile Fusion, con la tile ${formatTile(maxTile)}! Riesci a battermi? 👑")

@Composable
private fun TopBar(score: Long, best: Long, onPause: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Palette.panel)
                .border(1.dp, Palette.panelBorder, RoundedCornerShape(16.dp)).clickable(onClick = onPause),
            contentAlignment = Alignment.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(2) { Box(Modifier.size(6.dp, 20.dp).clip(RoundedCornerShape(2.dp)).background(Palette.text)) }
            }
        }
        Spacer(Modifier.width(10.dp))
        ScoreCard("👑", tr("Score", "Punteggio"), score, Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        ScoreCard("🏆", tr("Best", "Migliore"), best, Modifier.weight(1f))
    }
}

@Composable
private fun ScoreCard(icon: String, label: String, value: Long, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.height(52.dp).clip(shape).background(Palette.panel).border(1.dp, Palette.panelBorder, shape)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, fontSize = 22.sp)
        Column(Modifier.padding(start = 8.dp)) {
            Text(label, color = Palette.textDim, fontSize = 11.sp)
            Text(formatScore(value), color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun DailyBanner(target: Long, reached: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(Color(0x55FF8A1F), Color(0x33B388FF))))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("⭐", fontSize = 18.sp)
        Text(
            if (reached) tr("Daily challenge completed! Keep scoring", "Sfida del giorno completata! Continua a fare punti") else tr("Daily challenge: reach", "Sfida del giorno: raggiungi"),
            color = Palette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp).weight(1f),
        )
        if (!reached) TileView(target, 32.dp)
    }
}

/** Sopra il tabellone: il valore che nascerebbe chiudendo ora la catena. */
@Composable
private fun ChainPreview(ctrl: GameController) {
    Box(Modifier.height(44.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
        val p = ctrl.preview()
        val s = ctrl.state
        if (p != null && s != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${ctrl.chain.size} × ${formatTile(s.at(ctrl.chain[0]))}  =",
                    color = Palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(10.dp))
                TileView(p, 38.dp, selected = true)
            }
        } else if (ctrl.lastGain > 0) {
            Text("+${formatScore(ctrl.lastGain)}", color = Palette.gold, fontSize = 22.sp, fontWeight = FontWeight.Black, style = shadowText)
        }
    }
}

@Composable
private fun Board(ctrl: GameController) {
    val s = ctrl.state ?: return
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val shape = RoundedCornerShape(24.dp)
    BoxWithConstraints(
        Modifier.fillMaxWidth().aspectRatio(1f).shadow(16.dp, shape, spotColor = Color(0xFF7C4DFF))
            .clip(shape).background(Color(0x99150F3D)).border(1.5.dp, Color(0x887C6CF0), shape),
    ) {
        val gap = 7.dp
        val cell: Dp = (maxWidth - gap * (SIZE + 1)) / SIZE
        val cellPx = with(density) { cell.toPx() }
        val gapPx = with(density) { gap.toPx() }
        val stepPx = cellPx + gapPx

        fun cellAt(o: Offset, strict: Boolean): Int? {
            val c = ((o.x - gapPx) / stepPx).toInt()
            val r = ((o.y - gapPx) / stepPx).toInt()
            if (o.x < gapPx || o.y < gapPx || c !in 0 until SIZE || r !in 0 until SIZE) return null
            if (strict) {
                // Solo vicino al centro della tile: così passare in diagonale non tocca le vicine.
                val cx = gapPx + c * stepPx + cellPx / 2
                val cy = gapPx + r * stepPx + cellPx / 2
                if (hypot(o.x - cx, o.y - cy) > cellPx * 0.46f) return null
            }
            return r * SIZE + c
        }

        val input = Modifier.pointerInput(ctrl.armed, ctrl.over) {
            if (ctrl.over != null) return@pointerInput
            if (ctrl.armed != null) {
                detectTapGestures { o -> cellAt(o, false)?.let { ctrl.tapCell(it); haptic.performHapticFeedback(HapticFeedbackType.LongPress) } }
            } else {
                detectDragGestures(
                    onDragStart = { o -> cellAt(o, false)?.let { ctrl.dragStart(it); haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } },
                    onDrag = { change, _ ->
                        cellAt(change.position, true)?.let { if (ctrl.dragTo(it)) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    },
                    onDragEnd = { if (ctrl.dragEnd()) haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                    onDragCancel = { ctrl.cancelDrag() },
                )
            }
        }

        Box(Modifier.fillMaxSize().then(input)) {
            for (i in 0 until CELLS) {
                val r = Engine.row(i)
                val c = Engine.col(i)
                AnimatedTile(
                    value = s.at(i),
                    size = cell,
                    drop = ctrl.drops[i],
                    pop = ctrl.popAt == i,
                    tick = ctrl.tick,
                    stepPx = stepPx,
                    selected = i in ctrl.chain,
                    modifier = Modifier.offset(gap + (cell + gap) * c, gap + (cell + gap) * r),
                )
            }
            // Linea luminosa che collega le tile della catena.
            val chain = ctrl.chain
            if (chain.size >= 2) {
                Canvas(Modifier.fillMaxSize()) {
                    fun center(i: Int) = Offset(gapPx + Engine.col(i) * stepPx + cellPx / 2, gapPx + Engine.row(i) * stepPx + cellPx / 2)
                    for (k in 1 until chain.size) {
                        drawLine(Color(0x55FFFFFF), center(chain[k - 1]), center(chain[k]), strokeWidth = cellPx * 0.26f, cap = StrokeCap.Round)
                        drawLine(Color.White, center(chain[k - 1]), center(chain[k]), strokeWidth = cellPx * 0.08f, cap = StrokeCap.Round)
                    }
                    drawCircle(Color.White, radius = cellPx * 0.1f, center = center(chain.last()))
                }
            }
        }
    }
}

@Composable
private fun AnimatedTile(
    value: Long, size: Dp, drop: Int, pop: Boolean, tick: Int, stepPx: Float, selected: Boolean, modifier: Modifier,
) {
    val fall = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(tick) {
        if (drop > 0) {
            fall.snapTo(-drop.toFloat())
            fall.animateTo(0f, tween(durationMillis = 180 + drop * 60, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(tick, pop) {
        if (pop) {
            scale.snapTo(0.55f)
            scale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow))
        }
    }
    val sel = if (selected) 1.08f else 1f
    TileView(
        value, size, selected = selected,
        modifier = modifier.graphicsLayer {
            translationY = fall.value * stepPx
            scaleX = scale.value * sel
            scaleY = scale.value * sel
        },
    )
}

@Composable
private fun PowerUps(ctrl: GameController) {
    val s = ctrl.state ?: return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        PowerUpButton("💣", tr("Bomb", "Bomba"), s.bombs, ctrl.armed == PowerUp.BOMB) { ctrl.choosePowerUp(PowerUp.BOMB) }
        PowerUpButton("🔀", tr("Shuffle", "Mescola"), s.shuffles, false) { ctrl.choosePowerUp(PowerUp.SHUFFLE) }
        PowerUpButton("🔨", tr("Hammer", "Martello"), s.hammers, ctrl.armed == PowerUp.HAMMER) { ctrl.choosePowerUp(PowerUp.HAMMER) }
    }
}

@Composable
private fun PowerUpButton(icon: String, label: String, count: Int, armed: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.alpha(if (count > 0) 1f else 0.4f)) {
        Box(Modifier.size(76.dp)) {
            Box(
                Modifier.size(68.dp).align(Alignment.Center)
                    .shadow(if (armed) 16.dp else 6.dp, shape, spotColor = if (armed) Palette.gold else Color(0xFF7C4DFF))
                    .clip(shape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF2E2470), Color(0xFF1A1347))))
                    .border(if (armed) 3.dp else 1.5.dp, if (armed) Palette.gold else Color(0x997C6CF0), shape)
                    .clickable(enabled = count > 0, onClick = onClick),
                contentAlignment = Alignment.Center,
            ) { Text(icon, fontSize = 30.sp) }
            Box(
                Modifier.size(26.dp).align(Alignment.BottomEnd).clip(CircleShape).background(Palette.accent)
                    .border(2.dp, Color(0xFF1A1347), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text("$count", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black) }
        }
        Text(label, color = Palette.textDim, fontSize = 12.sp)
    }
}

// ----- finestre -----

@Composable
private fun Overlay(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xCC07051A)).pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(28.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2A1F6E), Color(0xFF17104A))))
                .border(1.5.dp, Palette.panelBorder, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
    }
}

@Composable
private fun PauseDialog(onResume: () -> Unit, onRestart: () -> Unit, onMenu: () -> Unit) = Overlay {
    Text(tr("Paused", "Pausa"), color = Palette.text, fontSize = 28.sp, fontWeight = FontWeight.Black)
    PillButton(tr("Resume", "Riprendi"), onClick = onResume)
    PillButton(tr("Restart", "Ricomincia"), colors = listOf(Color(0xFFB388FF), Color(0xFF6A1B9A)), onClick = onRestart)
    PillButton("Menu", subtitle = tr("Your game stays saved", "La partita resta salvata"), colors = listOf(Color(0xFF4FC3F7), Color(0xFF1565C0)), onClick = onMenu)
}

@Composable
private fun GameOverDialog(o: GameOver, onAgain: () -> Unit, onShare: () -> Unit, onMenu: () -> Unit) = Overlay {
    Text(tr("Game over", "Partita finita"), color = Palette.text, fontSize = 28.sp, fontWeight = FontWeight.Black)
    if (o.newRecord) Text(tr("🏆 New record!", "🏆 Nuovo record!"), color = Palette.gold, fontSize = 20.sp, fontWeight = FontWeight.Black)
    Text(formatScore(o.score), color = Palette.text, fontSize = 44.sp, fontWeight = FontWeight.Black, style = shadowText)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Highest tile ", "Tile più alta "), color = Palette.textDim, fontSize = 15.sp)
        TileView(o.maxTile, 36.dp)
    }
    if (o.rank > 0) Text(tr("#${o.rank} in your leaderboard", "${o.rank}° posto nella tua classifica"), color = Palette.textDim, fontSize = 15.sp)
    if (o.daily) Text(
        if (o.reached) tr("Daily challenge completed ✓", "Sfida del giorno completata ✓") else tr("Challenge not completed: a new one comes tomorrow", "Sfida non completata: domani ce n'è una nuova"),
        color = if (o.reached) Color(0xFF6BF2B2) else Palette.textDim, fontSize = 14.sp, textAlign = TextAlign.Center,
    )
    PillButton(tr("Play again", "Gioca ancora"), onClick = onAgain)
    PillButton(tr("Challenge a friend", "Sfida un amico"), subtitle = tr("Share your score", "Condividi il punteggio"), colors = listOf(Color(0xFF6BF2B2), Color(0xFF00897B)), onClick = onShare)
    PillButton("Menu", colors = listOf(Color(0xFF4FC3F7), Color(0xFF1565C0)), onClick = onMenu)
}

@Composable
private fun DailyWonDialog(target: Long, onClose: () -> Unit) = Overlay {
    Text(tr("🎉 Challenge completed!", "🎉 Sfida completata!"), color = Palette.gold, fontSize = 26.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
    TileView(target, 72.dp, selected = true)
    Text(
        tr("Reward: +1 bomb, +1 shuffle and +1 hammer in your next classic game.", "Premio: +1 bomba, +1 mescola e +1 martello nella prossima partita classica."),
        color = Palette.text, fontSize = 16.sp, textAlign = TextAlign.Center,
    )
    PillButton(tr("Keep playing", "Continua a giocare"), onClick = onClose)
}
