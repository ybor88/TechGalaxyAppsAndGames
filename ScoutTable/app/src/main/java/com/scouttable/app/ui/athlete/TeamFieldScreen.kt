// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.athlete

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.scouttable.app.data.Player
import com.scouttable.app.data.Sport
import com.scouttable.app.data.athlete.AthleteMetric
import com.scouttable.app.data.athlete.AthleteScoring
import com.scouttable.app.data.athlete.labelFor
import com.scouttable.app.data.rememberPlayerRepository
import com.scouttable.app.ui.common.LoadingBar
import com.scouttable.app.ui.common.PlayerAvatar
import com.scouttable.app.ui.common.flagEmojiFor
import com.scouttable.app.ui.theme.ScoutGreen

private val Turf = Color(0xFF2E7D32)
private val TurfDark = Color(0xFF276B2A)
private val Ice = Color(0xFFEAF4FB)
private val LineWhite = Color(0xFFF5F5F5)
private val HockeyRed = Color(0xFFD32F2F)
private val HockeyBlue = Color(0xFF1565C0)
private val Dirt = Color(0xFFB9784A)
private val Sand = Color(0xFFE9D5A1)
private val Wood = Color(0xFFC98A4B)
private val CourtOrange = Color(0xFFE5772E)
private val CourtBlue = Color(0xFF1565C0)
private val Asphalt = Color(0xFF4A4F55)

/** Roster di una squadra NFL: 11 titolari, gli altri in panchina fino a 53. */
private const val NFL_ROSTER = 53

/**
 * Righe della formazione (solo i titolari), dalla prima linea all'ultima: il migliore in classifica
 * va nella prima casella, poi gli altri riga per riga (le posizioni sono indicative, i ruoli non
 * vengono imposti).
 * - Football: 11 in campo (linea 5, 3 dietro, 3 in fondo);
 * - Rugby: i 15 (prima linea, seconda linea, terza linea, mediani, centri, ali ed estremo);
 * - Hockey: 6 (tre attaccanti, due difensori, il portiere);
 * - Baseball: 9 (tre esterni, quattro interni, lanciatore, ricevitore);
 * - Calcio a 5 e beach soccer: 5 (pivot, due laterali, centrale, portiere);
 * - Basket 3vs3: 3; Pallavolo: 6 (tre a rete, tre in seconda linea); Ciclismo: gli 8 di un Grande Giro.
 */
private fun formation(sport: Sport): List<Int> = when (sport) {
    Sport.FOOTBALL -> listOf(5, 3, 3)
    Sport.RUGBY -> listOf(3, 2, 3, 2, 2, 3)
    Sport.BASEBALL -> listOf(3, 4, 1, 1)
    Sport.CALCIO_A_5, Sport.BEACH_SOCCER -> listOf(1, 2, 1, 1)
    Sport.BASKET_3X3 -> listOf(1, 2)
    Sport.PALLAVOLO -> listOf(3, 3)
    Sport.CICLISMO -> listOf(1, 2, 2, 3)
    else -> listOf(3, 2, 1)
}

/** Quanti giocatori in panchina: solo il football ha la panchina (fino al roster NFL), gli altri sport solo i titolari. */
private fun benchSize(sport: Sport): Int = if (sport == Sport.FOOTBALL) NFL_ROSTER - formation(sport).sum() else 0

/** Proporzioni del campo (larghezza / altezza), vicine a quelle reali viste dall'alto. */
private fun fieldRatio(sport: Sport): Float = when (sport) {
    Sport.FOOTBALL -> 0.56f
    Sport.RUGBY -> 0.62f
    Sport.HOCKEY -> 0.47f
    Sport.BASEBALL -> 0.95f
    Sport.CALCIO_A_5 -> 0.6f
    Sport.BEACH_SOCCER -> 0.64f
    Sport.BASKET_3X3 -> 0.95f
    Sport.PALLAVOLO -> 0.55f
    else -> 0.75f
}

private fun fieldTitle(sport: Sport): String = when (sport) {
    Sport.FOOTBALL -> "Il campo da football"
    Sport.RUGBY -> "Il campo da rugby"
    Sport.BASEBALL -> "Il diamante"
    Sport.CALCIO_A_5 -> "Il campo di calcio a 5"
    Sport.BEACH_SOCCER -> "Il campo di beach soccer"
    Sport.BASKET_3X3 -> "Il campo 3vs3"
    Sport.PALLAVOLO -> "Il campo di pallavolo"
    Sport.CICLISMO -> "La squadra in corsa"
    else -> "La pista"
}

/**
 * "Formazione" degli sport di squadra: i migliori della lista per la classifica scelta schierati sul
 * campo disegnato, solo i titolari della squadra (nel football anche la panchina, fino al roster NFL di 53).
 */
@Composable
fun TeamFieldScreen(sport: Sport, padding: PaddingValues, onOpenPlayer: (String) -> Unit) {
    val repository = rememberPlayerRepository()
    val loaded by repository.observePlayers(sport).collectAsState<List<Player>, List<Player>?>(initial = null)
    val metrics = AthleteMetric.forSport(sport).take(4)
    var metricName by rememberSaveable(sport) { mutableStateOf(metrics.first().name) }
    val metric = AthleteMetric.valueOf(metricName)
    var female by rememberSaveable(sport) { mutableStateOf(false) }
    val ranked = remember(loaded, metric, female) { AthleteScoring.ranking(AthleteScoring.sameGroup(loaded.orEmpty(), sport, female), metric) }
    val rows = formation(sport)
    val onField = ranked.take(rows.sum())
    val bench = ranked.drop(rows.sum()).take(benchSize(sport))

    Column(modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(fieldTitle(sport), style = MaterialTheme.typography.titleMedium)
        Text(
            if (benchSize(sport) > 0) {
                "In campo gli ${rows.sum()} titolari migliori per la classifica scelta, il 1° in prima linea; in panchina " +
                    "i successivi fino a un roster NFL di $NFL_ROSTER. Tocca un giocatore per aprirlo."
            } else {
                "In campo solo i ${rows.sum()} titolari, i migliori per la classifica scelta (il 1° in prima linea). " +
                    "Tocca un ${AthleteScoring.athleteWord(sport)} per aprirlo."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 8.dp)) {
            metrics.forEach { m ->
                FilterChip(
                    selected = m == metric,
                    onClick = { metricName = m.name },
                    label = { Text(m.labelFor(sport)) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
        GenderSelector(female, { female = it })
        when {
            loaded == null -> LoadingBar(label = "Caricamento campo…")
            onField.isEmpty() -> Text(
                "Nessun ${AthleteScoring.athleteWord(sport)} con statistiche: usa \"Genera\" con i link Wikipedia.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> Box {
                Pitch(sport, onField, rows, metric, onOpenPlayer)
                com.scouttable.app.ui.common.LeagueBadges(sport, Modifier.align(Alignment.TopEnd).padding(8.dp))
            }
        }
        if (bench.isNotEmpty()) {
            Text(
                "In panchina (${bench.size})",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
            )
            bench.forEachIndexed { i, p ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { onOpenPlayer(p.id) }.padding(vertical = 4.dp),
                ) {
                    Text("${onField.size + i + 1}°", fontWeight = FontWeight.Bold, modifier = Modifier.width(40.dp))
                    PlayerAvatar(name = p.nome, logoPath = p.logoPath, size = 28.dp)
                    Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                        Text(p.nome)
                        if (p.ruolo.isNotBlank()) {
                            Text(p.ruolo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(AthleteScoring.formatValue(p, metric), color = ScoutGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            "Fonte: Wikipedia · © Roberto Di Flumeri",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

@Composable
private fun Pitch(sport: Sport, players: List<Player>, rows: List<Int>, metric: AthleteMetric, onOpenPlayer: (String) -> Unit) {
    val onIce = sport == Sport.HOCKEY
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(fieldRatio(sport))
            .clip(RoundedCornerShape(if (onIce) 48.dp else 16.dp))
            .drawBehind {
                when (sport) {
                    Sport.FOOTBALL -> drawFootballField()
                    Sport.RUGBY -> drawRugbyPitch()
                    Sport.BASEBALL -> drawBaseballField()
                    Sport.CALCIO_A_5 -> drawFutsalCourt()
                    Sport.BEACH_SOCCER -> drawBeachSoccerPitch()
                    Sport.BASKET_3X3 -> drawHalfCourt()
                    Sport.PALLAVOLO -> drawVolleyballCourt()
                    Sport.CICLISMO -> drawRoad()
                    else -> drawRink()
                }
            },
    ) {
        // Pallavolo: la squadra occupa la sua metà campo (sotto la rete).
        val top = if (sport == Sport.PALLAVOLO) maxHeight / 2 else 12.dp
        Column(
            modifier = Modifier.fillMaxSize().padding(start = 8.dp, end = 8.dp, top = top, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            var index = 0
            rows.forEach { count ->
                val line = players.drop(index).take(count)
                val start = index
                index += count
                if (line.isEmpty()) return@forEach
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    line.forEachIndexed { i, p ->
                        FieldSlot(start + i + 1, p, metric) { onOpenPlayer(p.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldSlot(position: Int, p: Player, metric: AthleteMetric, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(72.dp).clickable(onClick = onClick),
    ) {
        Box {
            PlayerAvatar(name = p.nome, logoPath = p.logoPath, size = 44.dp)
            Text(
                "$position",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clip(RoundedCornerShape(6.dp))
                    .drawBehind { drawRect(Color.Black.copy(alpha = 0.6f)) }
                    .padding(horizontal = 4.dp),
            )
        }
        // Nome e valore su un'etichetta scura: leggibili su erba, ghiaccio, sabbia, parquet e asfalto.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(top = 2.dp)
                .clip(RoundedCornerShape(6.dp))
                .drawBehind { drawRect(Color.Black.copy(alpha = 0.55f)) }
                .padding(horizontal = 4.dp),
        ) {
            Text(
                p.nome.substringAfterLast(' ').ifBlank { p.nome },
                color = LineWhite,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                "${flagEmojiFor(p.nazione)} ${AthleteScoring.formatValue(p, metric)}".trim(),
                color = Color(0xFFB9F6CA),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
    }
}

/** Campo da football visto dall'alto: erba a strisce, end zone colorate, linee ogni 10 yard. */
private fun DrawScope.drawFootballField() {
    drawRect(Turf)
    val endZone = size.height * 0.08f
    val playH = size.height - 2 * endZone
    // Strisce dell'erba ogni 10 yard.
    for (i in 0 until 10) {
        if (i % 2 == 1) drawRect(TurfDark, topLeft = Offset(0f, endZone + playH * i / 10), size = Size(size.width, playH / 10))
    }
    drawRect(Color(0xFF1B5E20), topLeft = Offset.Zero, size = Size(size.width, endZone))
    drawRect(Color(0xFF1B5E20), topLeft = Offset(0f, size.height - endZone), size = Size(size.width, endZone))
    val stroke = 2.dp.toPx()
    for (i in 0..10) {
        val y = endZone + playH * i / 10
        drawLine(LineWhite.copy(alpha = if (i == 0 || i == 10) 1f else 0.7f), Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
        // Hash mark al centro di ogni yard line.
        if (i in 1..9) {
            drawLine(LineWhite, Offset(size.width * 0.38f, y), Offset(size.width * 0.42f, y), strokeWidth = stroke)
            drawLine(LineWhite, Offset(size.width * 0.58f, y), Offset(size.width * 0.62f, y), strokeWidth = stroke)
        }
    }
    drawRect(LineWhite, style = Stroke(width = 3.dp.toPx()))
}

/** Campo da rugby: linee di meta, dei 22 metri, di metà campo (tratteggiate quelle dei 10 metri) e i pali ad H. */
private fun DrawScope.drawRugbyPitch() {
    drawRect(Turf)
    val inGoal = size.height * 0.07f
    val playH = size.height - 2 * inGoal
    for (i in 0 until 8) {
        if (i % 2 == 1) drawRect(TurfDark, topLeft = Offset(0f, inGoal + playH * i / 8), size = Size(size.width, playH / 8))
    }
    val stroke = 2.dp.toPx()
    fun line(fraction: Float, dashed: Boolean = false) {
        val y = inGoal + playH * fraction
        if (!dashed) {
            drawLine(LineWhite, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
        } else {
            var x = 0f
            val dash = 10.dp.toPx()
            while (x < size.width) {
                drawLine(LineWhite, Offset(x, y), Offset(minOf(x + dash, size.width), y), strokeWidth = stroke)
                x += dash * 2
            }
        }
    }
    line(0f); line(1f)
    line(0.22f); line(0.78f)
    line(0.5f)
    line(0.4f, dashed = true); line(0.6f, dashed = true)
    // Pali ad H sulle linee di meta.
    val postGap = size.width * 0.1f
    val cx = size.width / 2
    listOf(inGoal to -1f, size.height - inGoal to 1f).forEach { (y, dir) ->
        drawLine(LineWhite, Offset(cx - postGap / 2, y), Offset(cx - postGap / 2, y + dir * inGoal * 0.8f), strokeWidth = 3.dp.toPx())
        drawLine(LineWhite, Offset(cx + postGap / 2, y), Offset(cx + postGap / 2, y + dir * inGoal * 0.8f), strokeWidth = 3.dp.toPx())
        drawLine(LineWhite, Offset(cx - postGap / 2, y + dir * inGoal * 0.3f), Offset(cx + postGap / 2, y + dir * inGoal * 0.3f), strokeWidth = 3.dp.toPx())
    }
    drawRect(LineWhite, style = Stroke(width = 3.dp.toPx()))
}

/** Pista da hockey: ghiaccio, linea rossa centrale, linee blu, cerchi d'ingaggio, porte e aree del portiere. */
private fun DrawScope.drawRink() {
    val corner = CornerRadius(48.dp.toPx())
    drawRoundRect(Ice, cornerRadius = corner)
    val stroke = 3.dp.toPx()
    val h = size.height
    val w = size.width
    drawLine(HockeyRed, Offset(0f, h / 2), Offset(w, h / 2), strokeWidth = stroke * 1.5f)
    drawLine(HockeyBlue, Offset(0f, h * 0.33f), Offset(w, h * 0.33f), strokeWidth = stroke * 1.5f)
    drawLine(HockeyBlue, Offset(0f, h * 0.67f), Offset(w, h * 0.67f), strokeWidth = stroke * 1.5f)
    // Linee di porta.
    drawLine(HockeyRed, Offset(w * 0.06f, h * 0.07f), Offset(w * 0.94f, h * 0.07f), strokeWidth = stroke * 0.6f)
    drawLine(HockeyRed, Offset(w * 0.06f, h * 0.93f), Offset(w * 0.94f, h * 0.93f), strokeWidth = stroke * 0.6f)
    // Cerchio centrale e cerchi d'ingaggio.
    val r = w * 0.12f
    drawCircle(HockeyBlue, radius = r, center = Offset(w / 2, h / 2), style = Stroke(width = stroke * 0.7f))
    listOf(0.17f, 0.83f).forEach { fy ->
        listOf(0.25f, 0.75f).forEach { fx ->
            drawCircle(HockeyRed, radius = r, center = Offset(w * fx, h * fy), style = Stroke(width = stroke * 0.7f))
            drawCircle(HockeyRed, radius = 4.dp.toPx(), center = Offset(w * fx, h * fy))
        }
    }
    // Aree del portiere (semicerchi azzurri) e porte.
    val crease = w * 0.08f
    drawArc(Color(0xFF90CAF9), 0f, 180f, true, topLeft = Offset(w / 2 - crease, h * 0.07f - crease), size = Size(crease * 2, crease * 2))
    drawArc(Color(0xFF90CAF9), 180f, 180f, true, topLeft = Offset(w / 2 - crease, h * 0.93f - crease), size = Size(crease * 2, crease * 2))
    val goalW = w * 0.1f
    drawRect(HockeyRed, topLeft = Offset(w / 2 - goalW / 2, h * 0.07f - 8.dp.toPx()), size = Size(goalW, 8.dp.toPx()), style = Stroke(width = 2.dp.toPx()))
    drawRect(HockeyRed, topLeft = Offset(w / 2 - goalW / 2, h * 0.93f), size = Size(goalW, 8.dp.toPx()), style = Stroke(width = 2.dp.toPx()))
    drawRoundRect(Color(0xFFB0BEC5), cornerRadius = corner, style = Stroke(width = 4.dp.toPx()))
}

/** Diamante del baseball: erba, linee di foul, terra del diamante interno, basi, monte di lancio e muro dell'esterno. */
private fun DrawScope.drawBaseballField() {
    drawRect(Turf)
    val w = size.width
    val h = size.height
    val home = Offset(w / 2, h * 0.9f)
    // Muro dell'esterno: arco attorno a casa base.
    val wallR = h * 0.86f
    drawArc(TurfDark, 225f, 90f, true, topLeft = Offset(home.x - wallR, home.y - wallR), size = Size(wallR * 2, wallR * 2))
    drawArc(Turf, 225f, 90f, true, topLeft = Offset(home.x - wallR * 0.95f, home.y - wallR * 0.95f), size = Size(wallR * 1.9f, wallR * 1.9f))
    val d = w * 0.26f
    fun diamond(scale: Float): Path = Path().apply {
        moveTo(home.x, home.y + d * (scale - 1f) * 0.3f)
        lineTo(home.x + d * scale, home.y - d * scale)
        lineTo(home.x, home.y - 2 * d * scale)
        lineTo(home.x - d * scale, home.y - d * scale)
        close()
    }
    drawPath(diamond(1.35f), Dirt)
    drawPath(diamond(0.82f), TurfDark)
    val stroke = 2.dp.toPx()
    // Linee di foul fino al muro.
    drawLine(LineWhite, home, Offset(home.x - wallR * 0.7f, home.y - wallR * 0.7f), strokeWidth = stroke)
    drawLine(LineWhite, home, Offset(home.x + wallR * 0.7f, home.y - wallR * 0.7f), strokeWidth = stroke)
    // Basi e monte di lancio.
    val base = 7.dp.toPx()
    listOf(Offset(home.x + d, home.y - d), Offset(home.x, home.y - 2 * d), Offset(home.x - d, home.y - d)).forEach {
        drawRect(LineWhite, topLeft = Offset(it.x - base / 2, it.y - base / 2), size = Size(base, base))
    }
    drawCircle(Dirt, radius = d * 0.22f, center = Offset(home.x, home.y - d))
    drawCircle(LineWhite, radius = base * 0.6f, center = home)
}

/** Campo di calcio a 5: parquet, linee bianche, cerchio di centrocampo, aree di rigore a "D" e porte. */
private fun DrawScope.drawFutsalCourt() {
    drawRect(Wood)
    for (i in 0 until 12) {
        if (i % 2 == 0) drawRect(Color.Black.copy(alpha = 0.05f), topLeft = Offset(size.width * i / 12, 0f), size = Size(size.width / 12, size.height))
    }
    drawSmallPitchLines(LineWhite, goalAreaArc = true)
}

/** Campo di beach soccer: sabbia, linee blu, area di rigore (linea dei 9 metri) e porte. */
private fun DrawScope.drawBeachSoccerPitch() {
    drawRect(Sand)
    // Increspature della sabbia.
    for (i in 1 until 14) {
        drawLine(Color(0x22A07840), Offset(0f, size.height * i / 14), Offset(size.width, size.height * i / 14 + 6f), strokeWidth = 2f)
    }
    drawSmallPitchLines(CourtBlue, goalAreaArc = false)
}

/** Linee di un campo piccolo (calcio a 5 / beach soccer): perimetro, metà campo, cerchio, aree e porte. */
private fun DrawScope.drawSmallPitchLines(color: Color, goalAreaArc: Boolean) {
    val w = size.width
    val h = size.height
    val m = 10.dp.toPx()
    val stroke = 2.5f.dp.toPx()
    drawRect(color, topLeft = Offset(m, m), size = Size(w - 2 * m, h - 2 * m), style = Stroke(width = stroke))
    drawLine(color, Offset(m, h / 2), Offset(w - m, h / 2), strokeWidth = stroke)
    drawCircle(color, radius = w * 0.13f, center = Offset(w / 2, h / 2), style = Stroke(width = stroke))
    drawCircle(color, radius = 4.dp.toPx(), center = Offset(w / 2, h / 2))
    val areaR = w * 0.26f
    if (goalAreaArc) {
        drawArc(color, 0f, 180f, false, topLeft = Offset(w / 2 - areaR, m - areaR), size = Size(areaR * 2, areaR * 2), style = Stroke(width = stroke))
        drawArc(color, 180f, 180f, false, topLeft = Offset(w / 2 - areaR, h - m - areaR), size = Size(areaR * 2, areaR * 2), style = Stroke(width = stroke))
    } else {
        val areaY = (h - 2 * m) * 0.25f
        drawLine(color, Offset(m, m + areaY), Offset(w - m, m + areaY), strokeWidth = stroke)
        drawLine(color, Offset(m, h - m - areaY), Offset(w - m, h - m - areaY), strokeWidth = stroke)
    }
    val goalW = w * 0.2f
    val goalD = 8.dp.toPx()
    drawRect(color, topLeft = Offset(w / 2 - goalW / 2, m - goalD), size = Size(goalW, goalD), style = Stroke(width = stroke))
    drawRect(color, topLeft = Offset(w / 2 - goalW / 2, h - m), size = Size(goalW, goalD), style = Stroke(width = stroke))
}

/** Metà campo del basket 3vs3: canestro in alto, area, lunetta e arco dei 2 punti. */
private fun DrawScope.drawHalfCourt() {
    drawRect(CourtOrange)
    val w = size.width
    val h = size.height
    val m = 10.dp.toPx()
    val stroke = 2.5f.dp.toPx()
    drawRect(LineWhite, topLeft = Offset(m, m), size = Size(w - 2 * m, h - 2 * m), style = Stroke(width = stroke))
    val hoop = Offset(w / 2, m + h * 0.1f)
    // Arco dei 2 punti con i due tratti dritti laterali.
    val arcR = w * 0.4f
    drawArc(LineWhite, 0f, 180f, false, topLeft = Offset(hoop.x - arcR, hoop.y - arcR), size = Size(arcR * 2, arcR * 2), style = Stroke(width = stroke))
    drawLine(LineWhite, Offset(hoop.x - arcR, m), Offset(hoop.x - arcR, hoop.y), strokeWidth = stroke)
    drawLine(LineWhite, Offset(hoop.x + arcR, m), Offset(hoop.x + arcR, hoop.y), strokeWidth = stroke)
    // Area e lunetta.
    val keyW = w * 0.3f
    val keyH = h * 0.36f
    drawRect(Color(0x33FFFFFF), topLeft = Offset(w / 2 - keyW / 2, m), size = Size(keyW, keyH))
    drawRect(LineWhite, topLeft = Offset(w / 2 - keyW / 2, m), size = Size(keyW, keyH), style = Stroke(width = stroke))
    drawCircle(LineWhite, radius = keyW / 2, center = Offset(w / 2, m + keyH), style = Stroke(width = stroke))
    // Tabellone e canestro.
    drawLine(LineWhite, Offset(w / 2 - w * 0.08f, hoop.y - 10.dp.toPx()), Offset(w / 2 + w * 0.08f, hoop.y - 10.dp.toPx()), strokeWidth = 4.dp.toPx())
    drawCircle(Color(0xFFFF5722), radius = 7.dp.toPx(), center = hoop, style = Stroke(width = 3.dp.toPx()))
}

/** Campo di pallavolo: zona libera blu, campo arancione, rete al centro con i pali e linee d'attacco. */
private fun DrawScope.drawVolleyballCourt() {
    drawRect(CourtBlue)
    val w = size.width
    val h = size.height
    val mx = w * 0.1f
    val my = h * 0.06f
    val stroke = 2.5f.dp.toPx()
    drawRect(CourtOrange, topLeft = Offset(mx, my), size = Size(w - 2 * mx, h - 2 * my))
    drawRect(LineWhite, topLeft = Offset(mx, my), size = Size(w - 2 * mx, h - 2 * my), style = Stroke(width = stroke))
    val courtH = h - 2 * my
    // Linee d'attacco a 3 metri dalla rete (un terzo della metà campo).
    drawLine(LineWhite, Offset(mx, h / 2 - courtH / 6), Offset(w - mx, h / 2 - courtH / 6), strokeWidth = stroke)
    drawLine(LineWhite, Offset(mx, h / 2 + courtH / 6), Offset(w - mx, h / 2 + courtH / 6), strokeWidth = stroke)
    // Rete e pali.
    drawLine(Color(0xFF212121), Offset(mx * 0.4f, h / 2), Offset(w - mx * 0.4f, h / 2), strokeWidth = 5.dp.toPx())
    drawLine(LineWhite, Offset(mx * 0.4f, h / 2 - 1.dp.toPx()), Offset(w - mx * 0.4f, h / 2 - 1.dp.toPx()), strokeWidth = 1.5f.dp.toPx())
    drawCircle(LineWhite, radius = 5.dp.toPx(), center = Offset(mx * 0.4f, h / 2))
    drawCircle(LineWhite, radius = 5.dp.toPx(), center = Offset(w - mx * 0.4f, h / 2))
}

/** Strada del ciclismo vista dall'alto: asfalto, bordi d'erba, mezzeria tratteggiata e traguardo a scacchi. */
private fun DrawScope.drawRoad() {
    drawRect(Turf)
    val w = size.width
    val h = size.height
    val edge = w * 0.1f
    drawRect(Asphalt, topLeft = Offset(edge, 0f), size = Size(w - 2 * edge, h))
    val stroke = 3.dp.toPx()
    drawLine(LineWhite, Offset(edge + stroke, 0f), Offset(edge + stroke, h), strokeWidth = stroke)
    drawLine(LineWhite, Offset(w - edge - stroke, 0f), Offset(w - edge - stroke, h), strokeWidth = stroke)
    var y = 0f
    val dash = 18.dp.toPx()
    while (y < h) {
        drawLine(Color(0xFFFFEB3B), Offset(w / 2, y), Offset(w / 2, minOf(y + dash, h)), strokeWidth = stroke)
        y += dash * 2
    }
    // Traguardo a scacchi in alto.
    val cell = 8.dp.toPx()
    var x = edge
    var col = 0
    while (x < w - edge) {
        for (row in 0..1) {
            if ((col + row) % 2 == 0) drawRect(Color.White, topLeft = Offset(x, cell + row * cell), size = Size(cell, cell))
            else drawRect(Color.Black, topLeft = Offset(x, cell + row * cell), size = Size(cell, cell))
        }
        x += cell
        col++
    }
}
