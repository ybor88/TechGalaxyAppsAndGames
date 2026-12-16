// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.ui

import com.techgalaxy.soccermanager.i18n.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techgalaxy.soccermanager.data.Role

object Pal {
    val bg = Color(0xFF07122B)
    val bg2 = Color(0xFF0D1E45)
    val panel = Color(0xFF12275A)
    val panelHi = Color(0xFF1A3577)
    val line = Color(0xFF2B4C9B)
    val gold = Color(0xFFFFC83D)
    val green = Color(0xFF2ECC40)
    val greenDark = Color(0xFF128A2A)
    val red = Color(0xFFE53935)
    val text = Color.White
    val sub = Color(0xFFA9B8DD)
    val gem = Color(0xFF4FC3F7)
}

fun roleColor(r: Role) = when (r) {
    Role.GK -> Color(0xFFFFB300); Role.DF -> Color(0xFF42A5F5); Role.MF -> Color(0xFF66BB6A); Role.FW -> Color(0xFFEF5350)
}

fun ratingColor(r: Int) = when {
    r >= 85 -> Color(0xFF00E676); r >= 78 -> Color(0xFFB2FF59); r >= 70 -> Color(0xFFFFEB3B); r >= 62 -> Color(0xFFFFB74D); else -> Color(0xFFFF8A65)
}

@Composable
fun Background(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Pal.bg2, Pal.bg, Color(0xFF040A1A)))),
        content = content,
    )
}

/** Stemma a scudo con disegno, colori e sigla del club. */
@Composable
fun Badge(primary: Long, secondary: Long, pattern: Int, short: String, size: Dp, crown: Boolean = false) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width; val h = this.size.height
            val top = if (crown) h * 0.18f else h * 0.04f
            val shield = Path().apply {
                moveTo(w * 0.1f, top); lineTo(w * 0.9f, top)
                lineTo(w * 0.9f, top + (h - top) * 0.5f)
                quadraticTo(w * 0.88f, h * 0.86f, w * 0.5f, h * 0.98f)
                quadraticTo(w * 0.12f, h * 0.86f, w * 0.1f, top + (h - top) * 0.5f)
                close()
            }
            val p = Color(primary); val s = Color(secondary)
            drawPath(shield, p)
            clipPath(shield) {
                when (pattern % 6) {
                    1 -> for (i in 0 until 5 step 2) drawRect(s, Offset(w * (0.1f + i * 0.16f), 0f), Size(w * 0.16f, h))
                    2 -> drawRect(s, Offset(0f, top + (h - top) * 0.36f), Size(w, (h - top) * 0.22f))
                    3 -> drawPath(Path().apply { moveTo(0f, h); lineTo(w, top); lineTo(w, top + h * 0.25f); lineTo(w * 0.2f, h); close() }, s)
                    4 -> drawPath(Path().apply { moveTo(0f, top + h * 0.2f); lineTo(w * 0.5f, top + h * 0.5f); lineTo(w, top + h * 0.2f); lineTo(w, top + h * 0.38f); lineTo(w * 0.5f, top + h * 0.68f); lineTo(0f, top + h * 0.38f); close() }, s)
                    5 -> drawRect(s, Offset(w * 0.5f, 0f), Size(w * 0.5f, h))
                    else -> {}
                }
            }
            drawPath(shield, Pal.gold, style = Stroke(width = w * 0.06f))
            if (crown) {
                val c = Path().apply {
                    moveTo(w * 0.28f, top - h * 0.02f); lineTo(w * 0.24f, h * 0.02f); lineTo(w * 0.38f, top * 0.55f)
                    lineTo(w * 0.5f, 0f); lineTo(w * 0.62f, top * 0.55f); lineTo(w * 0.76f, h * 0.02f); lineTo(w * 0.72f, top - h * 0.02f); close()
                }
                drawPath(c, Pal.gold)
            }
        }
        val light = Color(primary).luminance() > 0.6f && (pattern % 6 == 0 || pattern % 6 == 2)
        Text(
            short.take(3), color = if (light) Color(0xFF111111) else Color.White, fontWeight = FontWeight.Black,
            fontSize = (size.value * 0.22f).sp, modifier = Modifier.padding(top = if (crown) size * 0.12f else 0.dp),
            style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(1f, 1f), 3f)),
        )
    }
}

fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

/** Maglia con numero, come nella schermata campo. */
@Composable
fun Jersey(primary: Long, secondary: Long, number: Int, size: Dp, goalkeeper: Boolean = false) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width; val h = this.size.height
            val shirt = Path().apply {
                moveTo(w * 0.32f, h * 0.08f); lineTo(w * 0.42f, h * 0.14f); lineTo(w * 0.58f, h * 0.14f); lineTo(w * 0.68f, h * 0.08f)
                lineTo(w * 0.96f, h * 0.26f); lineTo(w * 0.86f, h * 0.44f); lineTo(w * 0.76f, h * 0.38f)
                lineTo(w * 0.76f, h * 0.94f); lineTo(w * 0.24f, h * 0.94f); lineTo(w * 0.24f, h * 0.38f)
                lineTo(w * 0.14f, h * 0.44f); lineTo(w * 0.04f, h * 0.26f); close()
            }
            val main = if (goalkeeper) Color(0xFF26C6DA) else Color(primary)
            drawPath(shirt, main)
            clipPath(shirt) {
                drawRect(if (goalkeeper) Color(0xFF00838F) else Color(secondary), Offset(0f, h * 0.08f), Size(w, h * 0.06f))
                drawRect(Color.Black.copy(alpha = 0.18f), Offset(0f, h * 0.7f), Size(w, h * 0.3f))
            }
            drawPath(shirt, Color.Black.copy(alpha = 0.5f), style = Stroke(width = w * 0.03f))
        }
        val light = (if (goalkeeper) Color(0xFF26C6DA) else Color(primary)).luminance() > 0.6f
        Text("$number", color = if (light) Color(0xFF111111) else Color.White, fontWeight = FontWeight.Black,
            fontSize = (size.value * 0.3f).sp, modifier = Modifier.padding(top = size * 0.12f))
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, color: Color = Pal.panel, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape).background(color).border(1.dp, Pal.line.copy(alpha = 0.6f), shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(12.dp),
        content = content,
    )
}

@Composable
fun Pill(text: String, color: Color = Pal.panelHi, textColor: Color = Color.White, modifier: Modifier = Modifier, fontSize: Int = 13, onClick: (() -> Unit)? = null) {
    Box(
        modifier.clip(RoundedCornerShape(50)).background(color)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }.padding(horizontal = if (fontSize < 13) 4.dp else 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = textColor, fontWeight = FontWeight.Bold, fontSize = fontSize.sp, maxLines = 1) }
}

@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, color: Color = Pal.green, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.clip(shape)
            .background(if (enabled) Brush.verticalGradient(listOf(color, color.copy(red = color.red * 0.7f, green = color.green * 0.7f, blue = color.blue * 0.7f)))
            else Brush.verticalGradient(listOf(Color(0xFF3A4766), Color(0xFF2A3550))))
            .clickable(enabled = enabled, onClick = onClick).padding(vertical = 13.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp, textAlign = TextAlign.Center) }
}

@Composable
fun SubHeader(title: String, onBack: () -> Unit, right: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Pal.panel).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
            Text("←", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        right()
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, color = Pal.gold, fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
}

@Composable
fun Bar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    Box(modifier.height(height).clip(RoundedCornerShape(50)).background(Color(0x33FFFFFF))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height).clip(RoundedCornerShape(50)).background(color))
    }
}

@Composable
fun RoleTag(role: Role) {
    Box(Modifier.width(38.dp).clip(RoundedCornerShape(6.dp)).background(roleColor(role)).padding(vertical = 3.dp), contentAlignment = Alignment.Center) {
        Text(role.short, color = Color(0xFF111111), fontWeight = FontWeight.Black, fontSize = 11.sp)
    }
}

@Composable
fun Footer() {
    Text(
        tr("An AIForge exclusive game · © Roberto Di Flumeri", "Un gioco esclusivo AIForge · © Roberto Di Flumeri"), color = Pal.sub.copy(alpha = 0.7f), fontSize = 11.sp,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
    )
}

@Composable
fun RowSpaced(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}
