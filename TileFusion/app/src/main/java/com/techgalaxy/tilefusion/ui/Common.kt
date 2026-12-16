// Copyright © Roberto Di Flumeri
package com.techgalaxy.tilefusion.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Palette {
    val bgTop = Color(0xFF0E0A2E)
    val bgMid = Color(0xFF1B1150)
    val bgBottom = Color(0xFF2B1466)
    val panel = Color(0x66221A5C)
    val panelBorder = Color(0x557C6CF0)
    val gold = Color(0xFFFFC93C)
    val orange = Color(0xFFFF8A1F)
    val text = Color(0xFFF3F0FF)
    val textDim = Color(0xFFB9B2E6)
    val accent = Color(0xFF3FA9FF)

    private val tiles = listOf(
        Color(0xFF4FC3F7) to Color(0xFF1565C0), // 2
        Color(0xFFB388FF) to Color(0xFF6A1B9A), // 4
        Color(0xFFFF6FB0) to Color(0xFFC2185B), // 8
        Color(0xFFFFA94D) to Color(0xFFE65100), // 16
        Color(0xFFFFE27A) to Color(0xFFF2A100), // 32
        Color(0xFF6BF2B2) to Color(0xFF00897B), // 64
        Color(0xFFFF6B6B) to Color(0xFFB71C1C), // 128
        Color(0xFF5CF2FF) to Color(0xFF00838F), // 256
        Color(0xFF9AA8FF) to Color(0xFF283593), // 512
        Color(0xFFDDF55A) to Color(0xFF7C8B00), // 1024
        Color(0xFFFFD54F) to Color(0xFFFF6F00), // 2048
        Color(0xFFFF80AB) to Color(0xFF6A1B9A), // 4096
    )

    /** Colori (alto, basso) della tile: dal 2 in su, poi ricomincia il giro con le tile enormi. */
    fun tile(value: Long): Pair<Color, Color> {
        val exp = (63 - java.lang.Long.numberOfLeadingZeros(value.coerceAtLeast(2))) - 1
        return tiles[exp % tiles.size]
    }
}

/** 16384 -> "16K", 2097152 -> "2M": le tile enormi restano leggibili. */
fun formatTile(v: Long): String = when {
    v >= 10_000_000 -> "${v / 1_048_576}M"
    v >= 10_000 -> "${v / 1024}K"
    else -> v.toString()
}

fun formatScore(v: Long): String = "%,d".format(v).replace(',', '.')

val shadowText = TextStyle(shadow = Shadow(Color(0x88000000), Offset(0f, 4f), 8f))

/** Sfondo notturno con tramonto e montagne in basso, come nella locandina. */
@Composable
fun GameBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Palette.bgTop, Palette.bgMid, Palette.bgBottom))),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Stelline
            val stars = listOf(0.08f to 0.06f, 0.3f to 0.12f, 0.72f to 0.05f, 0.9f to 0.18f, 0.55f to 0.22f, 0.15f to 0.3f, 0.82f to 0.34f)
            stars.forEach { (x, y) -> drawCircle(Color(0x99FFFFFF), radius = 2.2f, center = Offset(w * x, h * y)) }
            // Tramonto
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xCCFF8A3D), Color(0x55E0457B), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.93f), radius = w * 0.75f,
                ),
                radius = w * 0.75f, center = Offset(w * 0.5f, h * 0.93f),
            )
            val back = Path().apply {
                moveTo(0f, h * 0.9f); lineTo(w * 0.18f, h * 0.84f); lineTo(w * 0.33f, h * 0.89f)
                lineTo(w * 0.52f, h * 0.82f); lineTo(w * 0.7f, h * 0.88f); lineTo(w * 0.86f, h * 0.83f)
                lineTo(w, h * 0.87f); lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(back, Color(0xFF3A1D6E))
            val front = Path().apply {
                moveTo(0f, h * 0.95f); lineTo(w * 0.25f, h * 0.9f); lineTo(w * 0.45f, h * 0.95f)
                lineTo(w * 0.65f, h * 0.91f); lineTo(w, h * 0.96f); lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(front, Color(0xFF1C0F42))
        }
        content()
    }
}

/** Tile con il numero: usata nel tabellone, nella guida e in classifica. */
@Composable
fun TileView(value: Long, size: Dp, modifier: Modifier = Modifier, selected: Boolean = false) {
    val (top, bottom) = Palette.tile(value)
    val label = formatTile(value)
    val factor = when (label.length) { 1, 2 -> 0.44f; 3 -> 0.34f; else -> 0.27f }
    val shape = RoundedCornerShape(size * 0.22f)
    Box(
        modifier
            .size(size)
            .shadow(if (selected) 14.dp else 6.dp, shape, ambientColor = top, spotColor = top)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color(0x55FFFFFF), shape),
        contentAlignment = Alignment.Center,
    ) {
        // Riflesso lucido nella metà alta, come le tile della locandina.
        Box(
            Modifier
                .fillMaxWidth()
                .height(size * 0.45f)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color.Transparent))),
        )
        Text(
            label,
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = (size.value * factor).sp,
            style = shadowText,
            textAlign = TextAlign.Center,
        )
    }
}

/** Pulsante a pillola con gradiente. */
@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    colors: List<Color> = listOf(Color(0xFFFFB347), Palette.orange),
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .shadow(8.dp, shape, spotColor = colors.last())
            .clip(shape)
            .background(Brush.horizontalGradient(colors))
            .border(1.dp, Color(0x66FFFFFF), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp, style = shadowText)
        if (subtitle != null) Text(subtitle, color = Color(0xEEFFFFFF), fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

/** Riquadro scuro semitrasparente con bordo viola. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(modifier.clip(shape).background(Palette.panel).border(1.dp, Palette.panelBorder, shape).padding(14.dp)) {
        content()
    }
}

@Composable
fun TopBack(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Palette.panel)
                .border(1.dp, Palette.panelBorder, RoundedCornerShape(14.dp)).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) { Text("←", color = Palette.text, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        Text(title, color = Palette.text, fontSize = 24.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(start = 14.dp))
    }
}

@Composable
fun Footer(modifier: Modifier = Modifier) {
    Text(
        tr("An AIForge exclusive game · © Roberto Di Flumeri", "Un gioco esclusivo AIForge · © Roberto Di Flumeri"),
        color = Palette.textDim, fontSize = 12.sp, textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}
