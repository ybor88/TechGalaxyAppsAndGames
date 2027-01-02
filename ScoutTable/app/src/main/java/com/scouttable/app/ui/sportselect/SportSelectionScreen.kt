// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.sportselect

import com.scouttable.app.i18n.tr

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scouttable.app.R
import com.scouttable.app.data.HiddenSports
import com.scouttable.app.data.Sport
import com.scouttable.app.data.lookup.DataSource
import com.scouttable.app.data.lookup.DataSources
import com.scouttable.app.data.lookup.SourceState
import com.scouttable.app.data.lookup.SourceStatus
import com.scouttable.app.ui.theme.ScoutGradient
import com.scouttable.app.ui.theme.ScoutGreen

@Composable
fun SportSelectionScreen(onSportSelected: (Sport) -> Unit) {
    val context = LocalContext.current
    var toHide by remember { mutableStateOf<Sport?>(null) }
    toHide?.let { sport ->
        AlertDialog(
            onDismissRequest = { toHide = null },
            title = { Text(tr("Remove the ${sport.label} card?", "Togliere la card ${sport.label}?")) },
            text = {
                Text(
                    tr(
                        "It disappears from this screen and you get no more notifications about it. Your players are not deleted: you can restore the card whenever you want from \"Removed cards\".",
                        "Sparisce da questa schermata e non ricevi più le sue notifiche. I tuoi giocatori non vengono cancellati: puoi ripristinare la card quando vuoi da \"Card tolte\".",
                    ),
                )
            },
            confirmButton = {
                TextButton({ HiddenSports.hide(context, sport); toHide = null }) { Text(tr("Remove", "Togli")) }
            },
            dismissButton = { TextButton({ toHide = null }) { Text(tr("Cancel", "Annulla")) } },
        )
    }
    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(R.drawable.app_logo),
                        contentDescription = "ScoutTable AI",
                        modifier = Modifier
                            .size(140.dp)
                            .padding(bottom = 8.dp),
                    )
                    Text(
                        text = "ScoutTable AI",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "IMPORT. ANALYZE. COMPARE.",
                        fontSize = 12.sp,
                        letterSpacing = 2.sp,
                        color = ScoutGreen,
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                    com.scouttable.app.i18n.LanguageSwitch(
                        accent = ScoutGreen,
                        onAccent = Color.White,
                        textColor = MaterialTheme.colorScheme.onBackground,
                        background = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(bottom = 24.dp),
                    )
                    Text(
                        text = tr("Choose the sport to scout", "Scegli lo sport da scoutare"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 16.dp),
                    )

                    // Basket regionale = leghe minori (playbasket.it): stesse funzioni, lista separata.
                    HOME_SPORTS.filter { it !in HiddenSports.hidden }.forEach { sport ->
                        SportCard(
                            title = sport.label,
                            icon = sportIcon(sport),
                            onClick = { onSportSelected(sport) },
                            onHide = { toHide = sport },
                        )
                    }
                    HiddenCards()
                    ExtraCard()
                    // Solo Basket, Calcio e Basket regionale: le card degli altri sport (lotta,
                    // motori, football, rugby, hockey...) sono nascoste ma il loro codice resta.

                    Text(
                        text = tr("Data source status", "Stato fonti dati"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 8.dp),
                    )
                }
            }
            items(DataSources.all) { source ->
                SourceStatusRow(source)
            }
        }
    }
}

private val HOME_SPORTS = listOf(Sport.BASKET, Sport.CALCIO, Sport.BASKET_REGIONALE)

private fun sportIcon(sport: Sport) = if (sport == Sport.CALCIO) Icons.Default.SportsSoccer else Icons.Default.SportsBasketball

/** Card in più, presente solo nella versione "game" a uso personale: le altre versioni non contengono quella schermata. */
@Composable
private fun ExtraCard() {
    val context = LocalContext.current
    val schermata = remember { runCatching { Class.forName("com.scouttable.app.game.GameActivity") }.getOrNull() } ?: return
    Card(
        onClick = { context.startActivity(Intent(context, schermata)) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(96.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF14213D)),
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            Icon(Icons.Default.SportsEsports, contentDescription = null, tint = Color(0xFF2FD07A), modifier = Modifier.size(32.dp))
            Text(tr("Career", "Carriera"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(tr("Live your matches in first person", "Vivi le tue partite in prima persona"), color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
        }
    }
}

/** Card tolte dall'utente: un tocco su "Ripristina" le rimette al loro posto, con i dati di prima. */
@Composable
private fun HiddenCards() {
    val context = LocalContext.current
    val removed = HOME_SPORTS.filter { it in HiddenSports.hidden }
    if (removed.isEmpty()) return
    Text(
        text = tr("Removed cards", "Card tolte"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
    )
    removed.forEach { sport ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(sportIcon(sport), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Text(
                sport.label,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
            TextButton({ HiddenSports.restore(context, sport) }) { Text(tr("Restore", "Ripristina")) }
        }
    }
}

@Composable
private fun SportCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    onHide: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .height(96.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ScoutGradient),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(32.dp))
                Text(text = title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            IconButton(onClick = onHide, modifier = Modifier.align(Alignment.TopEnd)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = tr("Remove the $title card", "Togli la card $title"),
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Riga cliccabile (apre l'homepage della fonte nel browser) con un pallino che indica se
 * risponde in questo momento: verde = online, rosso = offline/non raggiungibile, grigio = in
 * controllo. Il test avviene una volta al caricamento della schermata, non è un monitoraggio
 * continuo.
 */
@Composable
private fun SourceStatusRow(source: DataSource) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(SourceState.CHECKING) }

    LaunchedEffect(source) { state = SourceStatus.check(source) }

    Card(
        onClick = {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(source.homeUrl)))
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state == SourceState.CHECKING) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
            } else {
                val dotColor = if (state == SourceState.ONLINE) ScoutGreen else Color(0xFFE05C5C)
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
            Text(
                source.name,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
            Text(
                when (state) {
                    SourceState.CHECKING -> tr("checking…", "verifica…")
                    SourceState.ONLINE -> "online"
                    SourceState.OFFLINE -> tr("unreachable", "non raggiungibile")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
