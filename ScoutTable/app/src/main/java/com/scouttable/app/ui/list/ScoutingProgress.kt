// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scouttable.app.data.Player
import com.scouttable.app.i18n.tr
import kotlin.math.roundToInt

/** Quanti giocatori della sezione sono già stati visti, sul totale della lista (non sui filtri). */
data class ScoutingStats(val total: Int, val live: Int, val video: Int, val scouting: Int, val never: Int) {
    fun percent(n: Int): Int = if (total == 0) 0 else (n * 100.0 / total).roundToInt()

    companion object {
        fun of(players: List<Player>) = ScoutingStats(
            total = players.size,
            live = players.count { it.visionato },
            video = players.count { it.visionatoVideo },
            scouting = players.count { it.scouting },
            never = players.count { !it.visionato && !it.visionatoVideo },
        )
    }
}

@Composable
fun ScoutingProgress(players: List<Player>, modifier: Modifier = Modifier) {
    val stats = remember(players) { ScoutingStats.of(players) }
    if (stats.total == 0) return
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Quota(tr("👁 Seen live", "👁 Visionati"), stats.live, stats, Modifier.weight(1f))
                Quota(tr("🎬 On video", "🎬 Scout video"), stats.video, stats, Modifier.weight(1f))
                Quota(tr("🔎 Scouting", "🔎 Scout"), stats.scouting, stats, Modifier.weight(1f))
            }
            Text(
                if (stats.never == 0) tr("You have seen every player at least once.", "Hai visto tutti i giocatori almeno una volta.")
                else tr("Not seen yet, live or on video: ${stats.never} (${stats.percent(stats.never)}%)", "Mai visti, né dal vivo né in video: ${stats.never} (${stats.percent(stats.never)}%)"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun Quota(label: String, n: Int, stats: ScoutingStats, modifier: Modifier) {
    val v = stats.percent(n)
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text("$v%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        LinearProgressIndicator(progress = v / 100f, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), trackColor = MaterialTheme.colorScheme.background)
        Text(tr("$n of ${stats.total}", "$n su ${stats.total}"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
