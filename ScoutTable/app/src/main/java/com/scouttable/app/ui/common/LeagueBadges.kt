// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.scouttable.app.data.Sport
import com.scouttable.app.data.lookup.lookupHttpClient
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/** Organismo di riferimento di uno sport: sigla (mostrata se il logo non si carica) e voce en.wikipedia. */
data class League(val sigla: String, val enTitle: String)

/**
 * Leghe e federazioni di ogni sport, i cui loghi compaiono sui campi della formazione migliore e
 * nelle schermate "Miglior squadra/club". I loghi non sono inclusi nell'app: si leggono dall'infobox
 * della voce inglese di Wikipedia (come gli stemmi dei club) e si scaricano al momento.
 */
fun leagues(sport: Sport): List<League> = when (sport) {
    Sport.BASKET, Sport.BASKET_REGIONALE -> listOf(League("NBA", "National Basketball Association"), League("FIBA", "FIBA"))
    Sport.CALCIO -> listOf(League("FIFA", "FIFA"))
    Sport.HOCKEY -> listOf(League("NHL", "National Hockey League"))
    Sport.FOOTBALL -> listOf(League("NFL", "National Football League"))
    Sport.RUGBY -> listOf(League("World Rugby", "World Rugby"))
    Sport.MMA -> listOf(League("UFC", "Ultimate Fighting Championship"))
    Sport.WRESTLING -> listOf(League("WWE", "WWE"))
    // Pugilato: le quattro sigle mondiali principali.
    Sport.PUGILATO -> listOf(
        League("WBC", "World Boxing Council"),
        League("WBA", "World Boxing Association"),
        League("IBF", "International Boxing Federation"),
        League("WBO", "World Boxing Organization"),
    )
    Sport.KICKBOXING -> listOf(League("WAKO", "World Association of Kickboxing Organizations"))
    Sport.SUMO -> listOf(League("JSA", "Japan Sumo Association"))
    Sport.FORMULA1 -> listOf(League("F1", "Formula One"))
    Sport.MOTOGP -> listOf(League("MotoGP", "Grand Prix motorcycle racing"))
    Sport.BASEBALL -> listOf(League("MLB", "Major League Baseball"))
    Sport.CALCIO_A_5 -> listOf(League("FIFA Futsal", "FIFA Futsal World Cup"))
    Sport.BASKET_3X3 -> listOf(League("FIBA 3x3", "FIBA"))
    Sport.BEACH_SOCCER -> listOf(League("BSWW", "Beach Soccer Worldwide"))
    Sport.PALLAVOLO -> listOf(League("FIVB", "FIVB"))
    Sport.CICLISMO -> listOf(League("UCI", "Union Cycliste Internationale"))
}

/** Sigle di [leagues] (testo di riserva). */
fun leagueBadges(sport: Sport): List<String> = leagues(sport).map { it.sigla }

/** URL dei loghi delle leghe, letti una volta per sessione dall'infobox della voce inglese. */
object LeagueLogos {
    private const val USER_AGENT = "ScoutTableApp/1.0 (Android scouting app)"
    private val cache = mutableMapOf<String, String?>()

    fun cached(league: League): String? = synchronized(cache) { cache[league.enTitle] }

    suspend fun url(league: League): String? {
        synchronized(cache) { if (cache.containsKey(league.enTitle)) return cache[league.enTitle] }
        val url = withContext(Dispatchers.IO) { runCatching { resolve(league.enTitle) }.getOrNull() }
        synchronized(cache) { cache[league.enTitle] = url }
        return url
    }

    private fun raw(title: String, redirectsLeft: Int = 3): String? {
        val encoded = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
        val request = Request.Builder()
            .url("https://en.wikipedia.org/w/index.php?title=$encoded&action=raw")
            .header("User-Agent", USER_AGENT)
            .build()
        val body = lookupHttpClient.newCall(request).execute().use { if (it.isSuccessful) it.body?.string() else null } ?: return null
        val redirect = Regex("""^#REDIRECT\s*\[\[([^\]|#]+)""", RegexOption.IGNORE_CASE).find(body.trim())
        return if (redirect != null && redirectsLeft > 0) raw(redirect.groupValues[1].trim(), redirectsLeft - 1) else body
    }

    /** File del logo dall'infobox ("logo", poi "image"), come miniatura PNG larga 240 px. */
    private fun resolve(title: String): String? {
        val text = raw(title) ?: return null
        val file = listOf("logo", "logo_image", "image").firstNotNullOfOrNull { key ->
            Regex("""^\s*\|\s*$key\s*=[ \t]*([^\n]*)""", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE))
                .find(text)?.groupValues?.get(1)
                ?.replace(Regex("""^\[\[\s*"""), "")
                ?.substringBefore('|')
                ?.replace(Regex("""^(?:File|Image):""", RegexOption.IGNORE_CASE), "")
                ?.replace(Regex("""<!--.*""", RegexOption.DOT_MATCHES_ALL), "")
                ?.trim()
                ?.takeIf { Regex("""\.(svg|png|jpe?g|gif)$""", RegexOption.IGNORE_CASE).containsMatchIn(it) }
        } ?: return null
        return "https://en.wikipedia.org/wiki/Special:FilePath/" + URLEncoder.encode(file.replace(' ', '_'), "UTF-8") + "?width=240"
    }
}

/** Loghi delle leghe di [sport], su fondo bianco, da sovrapporre a un angolo del campo o accanto a un titolo. */
@Composable
fun LeagueBadges(sport: Sport, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        leagues(sport).forEach { LeagueLogo(it, compact = leagues(sport).size > 2) }
    }
}

@Composable
private fun LeagueLogo(league: League, compact: Boolean) {
    var url by remember(league) { mutableStateOf(LeagueLogos.cached(league)) }
    var failed by remember(league) { mutableStateOf(false) }
    LaunchedEffect(league) { if (url == null) url = LeagueLogos.url(league) }
    val height = if (compact) 30.dp else 40.dp
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.92f))
            .border(1.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        val logo = url
        if (logo != null && !failed) {
            AsyncImage(
                model = logo,
                contentDescription = league.sigla,
                contentScale = ContentScale.Fit,
                onError = { failed = true },
                modifier = Modifier.height(height).widthIn(max = if (compact) 56.dp else 84.dp),
            )
        } else {
            Text(
                league.sigla,
                color = Color(0xFF0B1220),
                fontSize = if (compact) 11.sp else 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
            )
        }
    }
}
