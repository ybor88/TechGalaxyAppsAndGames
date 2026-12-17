// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.ocr

import com.scouttable.app.i18n.tr

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.scouttable.app.data.Sport
import com.scouttable.app.data.ocr.OcrLine
import com.scouttable.app.data.ocr.OcrWord
import com.scouttable.app.data.ocr.StatsOcr
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

/** Testo di un'immagine letto con l'OCR di ML Kit sul dispositivo (l'immagine non viene inviata in rete). */
object StatsImageReader {
    suspend fun read(context: Context, uri: Uri): List<OcrLine> {
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val text = suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { cont.resume(it) }
                    .addOnFailureListener { cont.resumeWithException(it) }
            }
            return text.textBlocks.flatMap { it.lines }.map { line ->
                OcrLine(
                    line.text,
                    line.elements.mapNotNull { e ->
                        e.boundingBox?.let { b -> OcrWord(e.text, b.left, b.top, b.right, b.bottom) }
                    },
                )
            }
        } finally {
            recognizer.close()
        }
    }
}

/**
 * Pulsante "Statistiche da immagine": l'utente sceglie un'immagine (screenshot di una tabella di
 * carriera, scheda di un sito, foto di un tabellino), l'OCR la legge sul dispositivo e i numeri
 * riconosciuti per le statistiche [labels] (le etichette dei campi del dialogo) arrivano a
 * [onValues] come indice dell'etichetta -> valore. Con [autoLaunch] il selettore si apre subito.
 */
@Composable
fun StatsImageButton(
    sport: Sport,
    labels: List<String>,
    onValues: (Map<Int, Int>) -> Unit,
    modifier: Modifier = Modifier,
    autoLaunch: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        message = null
        scope.launch {
            message = runCatching {
                val lines = StatsImageReader.read(context, uri)
                val values = StatsOcr.extract(lines, labels.map { StatsOcr.specFor(sport, it) })
                onValues(values)
                when {
                    lines.isEmpty() -> tr("No readable text in the image.", "Nessun testo leggibile nell'immagine.")
                    values.isEmpty() -> tr("No statistics recognised: try a sharper image or one cropped to the table.", "Nessuna statistica riconosciuta: prova con un'immagine più nitida o ritagliata sulla tabella.")
                    else -> tr("Read ${values.size} statistics: ", "Lette ${values.size} statistiche: ") +
                        values.entries.joinToString(", ") { (i, v) -> "${labels[i]} $v" } + tr(". Check them before saving.", ". Controllale prima di salvare.")
                }
            }.getOrElse { e ->
                // Primo utilizzo: il modello OCR di Google Play può essere ancora in download.
                if (e.message.orEmpty().contains("download", ignoreCase = true)) {
                    tr("The text recognition model is downloading from Google Play: try again in a moment.", "Il modello di lettura del testo si sta scaricando da Google Play: riprova tra qualche istante.")
                } else {
                    tr("Reading the image failed: ${e.message ?: e.javaClass.simpleName}", "Lettura dell'immagine non riuscita: ${e.message ?: e.javaClass.simpleName}")
                }
            }
            busy = false
        }
    }
    val launch = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    LaunchedEffect(Unit) { if (autoLaunch) launch() }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { launch() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(if (busy) tr("Reading the image…", "Lettura dell'immagine…") else tr("Statistics from image", "Statistiche da immagine"), modifier = Modifier.padding(start = 8.dp))
            }
        }
        message?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
