// Copyright © Roberto Di Flumeri
package com.scamradar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scamradar.app.engine.Severity
import com.scamradar.app.engine.Verdict

object C {
    val bg = Color(0xFF050B24)
    val card = Color(0xFF0D1838)
    val cardHi = Color(0xFF15244F)
    val border = Color(0xFF243670)
    val cyan = Color(0xFF22D3EE)
    val violet = Color(0xFF8B5CF6)
    val magenta = Color(0xFFD946EF)
    val text = Color(0xFFE8EDFF)
    val muted = Color(0xFF9AA6CF)
    val green = Color(0xFF22C55E)
    val yellow = Color(0xFFFACC15)
    val orange = Color(0xFFFB923C)
    val red = Color(0xFFEF4444)
    val brand = Brush.horizontalGradient(listOf(cyan, violet, magenta))
}

fun verdictColor(v: Verdict) = when (v) {
    Verdict.SAFE -> C.green
    Verdict.CAUTION -> C.yellow
    Verdict.SCAM -> C.red
}

fun severityColor(s: Severity) = when (s) {
    Severity.GOOD -> C.green
    Severity.INFO -> C.cyan
    Severity.LOW -> C.yellow
    Severity.MEDIUM -> C.orange
    Severity.HIGH, Severity.CRITICAL -> C.red
}

@Composable
fun ScamRadarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.cyan, onPrimary = C.bg, secondary = C.violet, background = C.bg, surface = C.card,
            onBackground = C.text, onSurface = C.text, surfaceVariant = C.cardHi, onSurfaceVariant = C.muted,
            outline = C.border, error = C.red,
        ),
    ) { Surface(color = C.bg, content = content) }
}

/** Riquadro scuro con bordo, usato per tutte le sezioni. */
@Composable
fun Panel(modifier: Modifier = Modifier, title: String? = null, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(C.card)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (title != null) Text(title, color = C.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        content()
    }
}

/** Punto colorato con testo: usato per motivi e consigli. */
@Composable
fun Bullet(color: Color, title: String?, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(12.dp))
        Column {
            if (title != null) Text(title, color = C.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(body, color = if (title != null) C.muted else C.text, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

@Composable
fun Copyright() {
    Text(
        "© Roberto Di Flumeri",
        color = C.muted, fontSize = 12.sp, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
    )
}

@Composable
fun VSpace(h: Int) = Spacer(Modifier.height(h.dp))
