// CookForge — componenti grafici condivisi dalle schermate. © Roberto Di Flumeri
package com.cookforge.app.ui.componenti

import com.cookforge.app.i18n.tr
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cookforge.app.R
import com.cookforge.app.dati.Immagini
import com.cookforge.app.dati.Ricetta
import com.cookforge.app.ui.Colori

/** Immagine dal web; mentre carica (o se manca) mostra il logo su fondo crema. */
@Composable
fun ImmagineWeb(url: String?, modifier: Modifier = Modifier, descrizione: String? = null) {
    var bitmap by remember(url) { mutableStateOf(url?.let { Immagini.inCache(it) }) }
    LaunchedEffect(url) { if (url != null && bitmap == null) bitmap = Immagini.carica(url) }
    Box(modifier.background(Colori.ArancioChiaro), contentAlignment = Alignment.Center) {
        val b = bitmap
        if (b != null) {
            Image(b.asImageBitmap(), descrizione, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Image(painterResource(R.drawable.ic_launcher_fg), null, Modifier.fillMaxSize(0.7f), contentScale = ContentScale.Fit, alpha = 0.55f)
        }
    }
}

@Composable
fun Avatar(url: String?, nome: String, misura: Dp = 36.dp) {
    if (url != null) {
        ImmagineWeb(url, Modifier.size(misura).clip(CircleShape))
    } else {
        Box(Modifier.size(misura).clip(CircleShape).background(Colori.BluChiaro), contentAlignment = Alignment.Center) {
            Text(nome.take(1).uppercase(), color = Colori.Blu, fontWeight = FontWeight.Bold, fontSize = (misura.value * 0.45f).sp)
        }
    }
}

@Composable
fun Etichetta(testo: String, fondo: Color = Colori.ArancioChiaro, colore: Color = Color(0xFF9A3412), modifier: Modifier = Modifier) {
    Text(
        testo, color = colore, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(50)).background(fondo).padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

/** Card larga di una ricetta della community (liste e risultati). */
@Composable
fun CardRicetta(r: Ricetta, posizione: Int? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
            .border(1.dp, Colori.Bordo, RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            ImmagineWeb(r.foto, Modifier.size(92.dp).clip(RoundedCornerShape(14.dp)), r.titolo)
            if (posizione != null) {
                Text(
                    "#$posizione", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                    modifier = Modifier.padding(5.dp).clip(RoundedCornerShape(8.dp)).background(Colori.Arancio).padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(r.titolo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(tr("by ${r.autore.nome}", "di ${r.autore.nome}"), color = Colori.TestoSoft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (r.minuti > 0) Dato(Icons.Rounded.Schedule, "${r.minuti}′")
                Dato(Icons.Rounded.Favorite, "${r.like}", if (r.piace) Colori.Rosso else Colori.TestoSoft)
                Dato(Icons.Rounded.LocalFireDepartment, "${r.cucinataSettimana ?: r.cucinata}", Colori.Arancio)
                if (r.conIa) Icon(Icons.Rounded.AutoAwesome, tr("Made with AI", "Nata con l'IA"), tint = Colori.Viola, modifier = Modifier.size(16.dp))
            }
            r.corrispondenze?.takeIf { it > 0 }?.let {
                Spacer(Modifier.height(4.dp))
                Etichetta(if (it == 1) tr("1 of your ingredients", "1 tuo ingrediente") else tr("$it of your ingredients", "$it tuoi ingredienti"), Colori.VerdeChiaro, Color(0xFF166534))
            }
        }
    }
}

@Composable
fun Dato(icona: androidx.compose.ui.graphics.vector.ImageVector, testo: String, tinta: Color = Colori.TestoSoft) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icona, null, tint = tinta, modifier = Modifier.size(16.dp))
        Text(testo, color = Colori.TestoSoft, fontSize = 13.sp, modifier = Modifier.padding(start = 3.dp))
    }
}

@Composable
fun Titoletto(testo: String, modifier: Modifier = Modifier) {
    Text(testo, style = MaterialTheme.typography.titleLarge, modifier = modifier.padding(top = 18.dp, bottom = 8.dp))
}

@Composable
fun Caricamento(testo: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = Colori.Arancio)
        if (testo != null) Text(testo, color = Colori.TestoSoft, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
fun Vuoto(testo: String, azione: String? = null, onAzione: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(R.drawable.ic_launcher_fg), null, Modifier.size(90.dp), alpha = 0.6f)
        Text(testo, color = Colori.TestoSoft, textAlign = TextAlign.Center)
        if (azione != null) OutlinedButton(onClick = onAzione, modifier = Modifier.padding(top = 10.dp)) { Text(azione) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraIndietro(titolo: String, indietro: () -> Unit, azioni: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(titolo, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium) },
        navigationIcon = { IconButton(onClick = indietro) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "Indietro")) } },
        actions = { azioni() },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Colori.Sfondo),
        windowInsets = WindowInsets(0), // gli spazi di sistema li gestisce già lo Scaffold
    )
}

@Composable
fun Firma() {
    Text("© Roberto Di Flumeri · AIForge Community", color = Colori.TestoSoft, fontSize = 11.sp, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
}

