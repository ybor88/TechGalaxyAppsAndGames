// PayRecap — © Roberto Di Flumeri
package com.payrecap.app.dati

import com.payrecap.app.i18n.tr
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.payrecap.app.dominio.LettoreGriglia
import com.payrecap.app.dominio.ParserCedolino
import com.payrecap.app.dominio.Pezzo
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.rendering.ImageType
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.coroutines.resumeWithException

sealed class EsitoEstrazione {
    data class Testo(val testo: String, val metodo: String, val nomeFile: String?, val pezzi: List<Pezzo> = emptyList(),
        /** Le altre letture dello stesso documento: completano i campi che la migliore non ha trovato. */
        val altre: List<Pair<String, List<Pezzo>>> = emptyList()) : EsitoEstrazione()
    data object PasswordRichiesta : EsitoEstrazione()
    data object PasswordErrata : EsitoEstrazione()
    data class Errore(val messaggio: String) : EsitoEstrazione()
}

/**
 * Legge il testo di un cedolino, con la posizione di ogni parola. Tutto avviene sul telefono, senza connessione:
 *  - PDF digitale: testo estratto direttamente (anche se protetto da password);
 *  - PDF scansionato, con caratteri non leggibili o con le etichette stampate come disegno: OCR delle pagine;
 *  - foto o immagine: OCR, raddrizzando le foto storte o girate.
 * Se una lettura riconosce poco si prova la successiva e si tiene la migliore, secondo [valuta].
 */
class Estrattore(private val context: Context, private val analizza: (String, List<Pezzo>) -> ParserCedolino.Risultato) {

    private fun valuta(testo: String, pezzi: List<Pezzo>): Int = analizza(testo, pezzi).punti
    private fun completa(pezzi: List<Pezzo>): Boolean = analizza(LettoreGriglia.righeDiTesto(pezzi), pezzi).let { it.punti >= BUONA && it.campiMancanti.isEmpty() }

    @Volatile private var pdfboxPronto = false

    private class Lettura(val testo: String, val pezzi: List<Pezzo>, val metodo: String, val punti: Int)

    suspend fun estrai(uri: Uri, password: String? = null): EsitoEstrazione = withContext(Dispatchers.IO) {
        val nome = nomeFile(uri)
        try {
            // conta il contenuto, non l'estensione: email e gestionali danno spesso nomi e tipi generici
            val inizio = context.contentResolver.openInputStream(uri)?.use { s -> ByteArray(1024).let { b -> val n = s.read(b); if (n > 0) String(b, 0, n, Charsets.ISO_8859_1) else "" } }
                ?: return@withContext EsitoEstrazione.Errore(tr("File not accessible.", "File non accessibile."))
            if (inizio.contains("%PDF-")) estraiPdf(uri, password, nome)
            else estraiImmagine(uri, nome)
        } catch (e: OutOfMemoryError) {
            EsitoEstrazione.Errore(tr("The document is too large to process.", "Il documento è troppo grande da elaborare."))
        } catch (e: Exception) {
            EsitoEstrazione.Errore(tr("Unable to read the document: ${e.message ?: e.javaClass.simpleName}", "Impossibile leggere il documento: ${e.message ?: e.javaClass.simpleName}"))
        }
    }

    // ------------------------------------------------------------ PDF

    /** Raccoglie le parole con le coordinate; le pagine sono messe una sotto l'altra. */
    private class Parole : PDFTextStripper() {
        val pezzi = mutableListOf<Pezzo>()
        /** Le parole della pagina per direzione: le scritte girate sul bordo non devono mischiarsi alle righe. */
        private val versi = mutableMapOf<Int, MutableList<Pezzo>>()
        private var base = 0f

        init { sortByPosition = true }

        override fun writeString(text: String, textPositions: List<TextPosition>) {
            val sb = StringBuilder(); var x0 = 0f; var x1 = 0f; var y0 = 0f; var y1 = 0f
            val verso = versi.getOrPut(textPositions.firstOrNull()?.dir?.toInt() ?: 0) { mutableListOf() }
            fun chiudi() { if (sb.isNotBlank()) verso += Pezzo(sb.toString().trim(), x0, base + y0, x1, base + y1); sb.clear() }
            for (t in textPositions) {
                val u = t.unicode ?: continue
                // altezza piena della riga, come nell'OCR: PdfBox darebbe solo quella delle maiuscole
                val corpo = max(t.fontSizeInPt, t.heightDir / 0.75f).coerceIn(3f, 60f); val su = t.yDirAdj - corpo * 0.82f; val giu = t.yDirAdj + corpo * 0.22f
                if (u.isBlank() || (sb.isNotEmpty() && t.xDirAdj - x1 > corpo * 0.16f)) chiudi()
                if (u.isBlank()) continue
                if (sb.isEmpty()) { x0 = t.xDirAdj; y0 = su; y1 = giu }
                sb.append(u); x1 = t.xDirAdj + t.widthDirAdj; y0 = minOf(y0, su); y1 = max(y1, giu)
            }
            chiudi()
            super.writeString(text, textPositions)
        }

        override fun endPage(page: com.tom_roush.pdfbox.pdmodel.PDPage?) {
            versi.values.maxByOrNull { v -> v.sumOf { it.testo.length } }?.let { pezzi += it }
            versi.clear()
            base += (page?.mediaBox?.let { max(it.height, it.width) } ?: 850f) + 40f
            super.endPage(page)
        }
    }

    private suspend fun estraiPdf(uri: Uri, password: String?, nome: String?): EsitoEstrazione {
        if (!pdfboxPronto) {
            PDFBoxResourceLoader.init(context.applicationContext)
            pdfboxPronto = true
        }
        val input = context.contentResolver.openInputStream(uri) ?: return EsitoEstrazione.Errore(tr("File not accessible.", "File non accessibile."))
        val doc = try {
            input.use { if (password != null) PDDocument.load(it, password) else PDDocument.load(it) }
        } catch (e: InvalidPasswordException) {
            return if (password == null) EsitoEstrazione.PasswordRichiesta else EsitoEstrazione.PasswordErrata
        }
        doc.use {
            if (doc.isEncrypted) doc.isAllSecurityToBeRemoved = true
            val letture = mutableListOf<Lettura>()
            runCatching {
                val s = Parole().apply { endPage = minOf(doc.numberOfPages, 6) }
                val testo = s.getText(doc)
                if (testo.count { c -> c.isLetterOrDigit() } >= 40) letture += lettura(testo, s.pezzi, tr("PDF text", "Testo PDF"))
            }
            if ((letture.maxOfOrNull { l -> l.punti } ?: 0) < BUONA) {
                // scansione, caratteri senza tabella o modulo prestampato come immagine: si leggono le pagine come le vede l'occhio
                val renderer = PDFRenderer(doc)
                val pezzi = mutableListOf<Pezzo>()
                var base = 0f
                for (p in 0 until minOf(doc.numberOfPages, 4)) {
                    val box = doc.getPage(p).cropBox
                    val scala = (2400f / max(box.width, box.height)).coerceIn(1f, 4f)
                    val bmp = renderer.renderImage(p, scala, ImageType.RGB)
                    val una = ocrMigliore(bmp).first()
                    pezzi += una.map { z -> z.copy(y0 = z.y0 + base, y1 = z.y1 + base) }
                    base += bmp.height + 60f
                    bmp.recycle()
                    if (valuta(LettoreGriglia.righeDiTesto(pezzi), pezzi) >= BUONA) break
                }
                if (pezzi.isNotEmpty()) letture += lettura(LettoreGriglia.righeDiTesto(pezzi), pezzi, tr("Scanned PDF OCR", "OCR PDF scansionato"))
            }
            return esito(letture, nome)
        }
    }

    private fun lettura(testo: String, pezzi: List<Pezzo>, metodo: String) = Lettura(testo, pezzi, metodo, valuta(testo, pezzi))

    private fun esito(letture: List<Lettura>, nome: String?): EsitoEstrazione {
        val m = letture.maxByOrNull { it.punti } ?: return EsitoEstrazione.Testo("", "", nome)
        return EsitoEstrazione.Testo(m.testo, m.metodo, nome, m.pezzi, letture.filter { it !== m }.sortedByDescending { it.punti }.map { it.testo to it.pezzi })
    }

    // ------------------------------------------------------------ immagini

    private suspend fun estraiImmagine(uri: Uri, nome: String?): EsitoEstrazione {
        val misura = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, misura) }
        val lato = max(misura.outWidth, misura.outHeight)
        if (lato <= 0) return EsitoEstrazione.Errore(tr("This is not a PDF or an image.", "Il file non è un PDF né un'immagine."))
        var campione = 1
        while (lato / (campione * 2) >= 2600) campione *= 2
        val grezza = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = campione }) }
            ?: return EsitoEstrazione.Errore(tr("Unable to open the image.", "Impossibile aprire l'immagine."))
        val gradi = runCatching { context.contentResolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } }.getOrNull() ?: 0
        // le foto piccole (WhatsApp, schermate) si ingrandiscono: i caratteri minuti diventano leggibili
        val scala = (2400f / max(grezza.width, grezza.height)).coerceIn(0.5f, 2.6f)
        val bmp = trasforma(grezza, gradi.toFloat(), if (scala in 0.85f..1.15f) 1f else scala)
        return esito(ocrMigliore(bmp).map { p -> lettura(LettoreGriglia.righeDiTesto(p), p, tr("Image OCR", "OCR immagine")) }, nome)
    }

    private fun trasforma(b: Bitmap, gradi: Float, scala: Float): Bitmap {
        if (gradi == 0f && scala == 1f) return b
        return Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postScale(scala, scala); postRotate(gradi) }, true)
    }

    /** Scala di grigi con più contrasto: aiuta con fotocopie sbiadite, ombre e caselle colorate. */
    private fun contrasto(b: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        val m = ColorMatrix().apply { setSaturation(0f) }
        val k = 1.7f; val t = 255 * (1 - k) * 0.62f
        m.postConcat(ColorMatrix(floatArrayOf(k, 0f, 0f, 0f, t, 0f, k, 0f, 0f, t, 0f, 0f, k, 0f, t, 0f, 0f, 0f, 1f, 0f)))
        Canvas(out).apply { drawColor(Color.WHITE); drawBitmap(b, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(m) }) }
        return out
    }

    /** Prova la pagina com'è, poi con più contrasto e infine girata: si ferma appena la lettura è buona. */
    private suspend fun ocrMigliore(bmp: Bitmap): List<List<Pezzo>> {
        val tutte = mutableListOf<List<Pezzo>>()
        var migliore = ocr(bmp)
        var punti = valuta(LettoreGriglia.righeDiTesto(migliore), migliore)
        suspend fun prova(b: Bitmap) {
            val p = ocr(b)
            tutte += p
            val v = valuta(LettoreGriglia.righeDiTesto(p), p)
            if (v > punti) { migliore = p; punti = v }
            b.recycle()
        }
        tutte += migliore
        // se manca anche un solo campo si rilegge con più contrasto e poi più in grande: spesso le lettere piccole escono così
        if (!completa(migliore)) prova(contrasto(bmp))
        if (punti >= 6 && !completa(migliore) && max(bmp.width, bmp.height) < 3000) prova(trasforma(bmp, 0f, 1.4f))
        if (punti < 6) for (g in listOf(90f, 270f, 180f)) { if (punti >= BUONA) break; prova(trasforma(bmp, g, 1f)) }
        return listOf(migliore) + tutte.filter { it !== migliore }
    }

    private suspend fun ocr(bmp: Bitmap): List<Pezzo> {
        val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val risultato = suspendCancellableCoroutine { cont ->
                client.process(InputImage.fromBitmap(bmp, 0))
                    .addOnSuccessListener { cont.resume(it) }
                    .addOnFailureListener { cont.resumeWithException(it) }
            }
            val righe = risultato.textBlocks.flatMap { it.lines }
            // inclinazione della pagina: mediana delle righe abbastanza lunghe, poi tutte le parole si raddrizzano
            val angoli = righe.mapNotNull { l -> l.cornerPoints?.takeIf { p -> p.size == 4 && l.text.length >= 6 }?.let { p -> atan2((p[1].y - p[0].y).toDouble(), (p[1].x - p[0].x).toDouble()) } }.sorted()
            val a = if (angoli.isEmpty()) 0.0 else -angoli[angoli.size / 2]
            val c = cos(a).toFloat(); val s = sin(a).toFloat()
            return righe.flatMap { it.elements }.mapNotNull { e ->
                val p = e.cornerPoints?.takeIf { it.size == 4 } ?: return@mapNotNull null
                val x = p.map { it.x * c - it.y * s }; val y = p.map { it.x * s + it.y * c }
                Pezzo(e.text, minOf(x[0], x[3]), (y[0] + y[1]) / 2, maxOf(x[1], x[2]), (y[2] + y[3]) / 2).takeIf { it.x1 > it.x0 && it.y1 > it.y0 }
            }
        } finally {
            client.close()
        }
    }

    private companion object { const val BUONA = 13 }

    private fun nomeFile(uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Exception) {
        uri.lastPathSegment
    }
}
