// PayRecap — © Roberto Di Flumeri
package com.payrecap.app.dati

import com.payrecap.app.i18n.tr
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.payrecap.app.dominio.LettoreGriglia
import com.payrecap.app.dominio.ModuloNoto
import com.payrecap.app.dominio.ParserCedolino
import com.payrecap.app.dominio.Pezzo
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.rendering.ImageType
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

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
    private fun completa(pezzi: List<Pezzo>): Boolean = analizza(LettoreGriglia.righeDiTesto(pezzi), pezzi).let { it.punti >= BUONA && it.quadra && it.campiMancanti.isEmpty() }

    @Volatile private var pdfboxPronto = false

    private class Lettura(val testo: String, val pezzi: List<Pezzo>, val metodo: String, val punti: Int)

    /** A che punto è la lettura (0..1) e quale passaggio sta facendo. */
    @Volatile var avanzamento: (Float, Int) -> Unit = { _, _ -> }
    private var inizio = 0L
    private var passaggio = 1
    private fun tempoFinito() = System.nanoTime() - inizio > TEMPO * 1_000_000_000L

    suspend fun estrai(uri: Uri, password: String? = null): EsitoEstrazione = withContext(Dispatchers.Default) {
        inizio = System.nanoTime(); passaggio = 1
        occhio.avanza = { q -> ensureActive(); avanzamento(q, passaggio) }
        val nome = nomeFile(uri)
        try {
            // conta il contenuto, non l'estensione: email e gestionali danno spesso nomi e tipi generici
            val inizio = context.contentResolver.openInputStream(uri)?.use { s -> ByteArray(1024).let { b -> val n = s.read(b); if (n > 0) String(b, 0, n, Charsets.ISO_8859_1) else "" } }
                ?: return@withContext EsitoEstrazione.Errore(tr("File not accessible.", "File non accessibile."))
            if (inizio.contains("%PDF-")) estraiPdf(uri, password, nome)
            else estraiImmagine(uri, nome)
        } catch (e: CancellationException) {
            throw e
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
                val pezzi = mutableListOf<Pezzo>()
                var base = 0f
                Pagine(doc).use { pagine ->
                    for (p in 0 until minOf(doc.numberOfPages, 4)) {
                        if (p > 0 && tempoFinito()) break
                        val bmp = pagine.immagine(p)
                        val una = ocrMigliore(bmp).first()
                        pezzi += una.map { z -> z.copy(y0 = z.y0 + base, y1 = z.y1 + base) }
                        base += bmp.height + 60f
                        bmp.recycle()
                        if (valuta(LettoreGriglia.righeDiTesto(pezzi), pezzi) >= BUONA) break
                    }
                }
                if (pezzi.isNotEmpty()) letture += lettura(LettoreGriglia.righeDiTesto(pezzi), pezzi, tr("Scanned PDF OCR", "OCR PDF scansionato"))
            }
            return esito(letture, nome)
        }
    }

    /** Le pagine come immagini, con il lettore PDF di Android (molto più veloce di PdfBox, che resta di riserva). */
    private inner class Pagine(private val doc: PDDocument) : java.io.Closeable {
        private val copia = File(context.cacheDir, "pagine.pdf")
        private var pdf: PdfRenderer? = null
        init { // la copia temporanea è senza password: si cancella appena finito
            pdf = try { doc.save(copia); PdfRenderer(ParcelFileDescriptor.open(copia, ParcelFileDescriptor.MODE_READ_ONLY)) } catch (e: Exception) { null }
        }

        fun immagine(p: Int): Bitmap {
            pdf?.let { r ->
                try {
                    r.openPage(p).use { pg ->
                        val k = (2400f / max(pg.width, pg.height)).coerceIn(0.2f, 4f)
                        return Bitmap.createBitmap(max(1, (pg.width * k).toInt()), max(1, (pg.height * k).toInt()), Bitmap.Config.ARGB_8888).also { it.eraseColor(Color.WHITE); pg.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT) }
                    }
                } catch (_: Exception) { }
            }
            val box = doc.getPage(p).cropBox
            return PDFRenderer(doc).renderImage(p, (2400f / max(box.width, box.height)).coerceIn(0.2f, 4f), ImageType.RGB)
        }

        override fun close() { runCatching { pdf?.close() }; copia.delete() }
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
        val bmp = if (gradi == 0) grezza else Bitmap.createBitmap(grezza, 0, 0, grezza.width, grezza.height, Matrix().apply { postRotate(gradi.toFloat()) }, true)
        return esito(ocrMigliore(bmp).map { p -> lettura(LettoreGriglia.righeDiTesto(p), p, tr("Image OCR", "OCR immagine")) }, nome)
    }

    private val occhio by lazy { LettoreImmagini(context.applicationContext) }

    /** Legge l'immagine; se manca qualcosa o i conti non tornano la rilegge a grandezze diverse. La prima della lista è la migliore. */
    private fun ocrMigliore(bmp: Bitmap): List<List<Pezzo>> {
        // le foto piccole (WhatsApp, schermate) si ingrandiscono: i caratteri minuti diventano leggibili
        val base = min(2300f, max(bmp.width, bmp.height) * 2.5f)
        var verso = 0
        var v = conPocaMemoria { occhio.vedi(bmp, base, 0) }
        if (v.inPiedi) { // foto girata: si prova nei due versi
            verso = if (occhio.vedi(bmp, base, 90, true).fiducia >= occhio.vedi(bmp, base, 270, true).fiducia) 90 else 270
            v = occhio.vedi(bmp, base, verso)
        } else if (v.fiducia < 0.75 && occhio.vedi(bmp, base, 180, true).fiducia > v.fiducia + 0.05) { verso = 180; v = occhio.vedi(bmp, base, 180) }
        val letture = mutableListOf(v.pezzi)
        // etichette illeggibili ma modulo conosciuto: si rileggono solo le sue caselle, da vicino
        if (!completa(v.pezzi)) ModuloNoto.trova(v.pezzi)?.let { m ->
            passaggio++
            try { (v.pezzi + conPocaMemoria { occhio.rileggi(bmp, v, base, verso, m) }).let { if (valuta(LettoreGriglia.righeDiTesto(it), it) > valuta(LettoreGriglia.righeDiTesto(v.pezzi), v.pezzi)) letture[0] = it } } catch (_: OutOfMemoryError) { }
        }
        for (k in listOf(0.72f, 1.3f)) {
            // sui telefoni lenti ci si ferma alla lettura già fatta: meglio un campo da controllare che un'attesa infinita
            if (tempoFinito() || letture.any(::completa)) break
            passaggio++
            // la memoria può non bastare per la copia più grande: le letture già fatte restano valide
            try { letture += occhio.vedi(bmp, base * k, verso).pezzi } catch (e: OutOfMemoryError) { break }
        }
        return letture.sortedByDescending { valuta(LettoreGriglia.righeDiTesto(it), it) }
    }

    /** Se la memoria finisce si riprova una volta, un lotto alla volta, invece di accontentarsi di una lettura a metà. */
    private fun <T> conPocaMemoria(f: () -> T): T = try { f() } catch (e: CancellationException) { throw e } catch (e: Throwable) {
        if (occhio.unoSolo || e !is OutOfMemoryError && e !is ai.onnxruntime.OrtException) throw e
        occhio.unoSolo = true; System.gc(); f()
    }

    private companion object {
        const val BUONA = 13
        /** Secondi dopo i quali non si comincia un'altra lettura della stessa pagina. */
        const val TEMPO = 20
    }

    private fun nomeFile(uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Exception) {
        uri.lastPathSegment
    }
}
