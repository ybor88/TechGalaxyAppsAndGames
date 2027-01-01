// PayRecap — © Roberto Di Flumeri
package com.payrecap.app.dati

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.os.Process
import com.payrecap.app.dominio.ModuloNoto
import com.payrecap.app.dominio.Pezzo
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Trova le scritte in un'immagine e le legge, sul telefono e senza connessione (modelli PP-OCR, licenza Apache 2.0).
 * Stessa logica di lettore.js nella versione web: se cambi una regola qui, cambiala anche là.
 */
class LettoreImmagini(private val context: Context) {

    class Vista(val inPiedi: Boolean, val pezzi: List<Pezzo>, val fiducia: Double, val storta: Float = 0f, val largo: Int = 0)

    /** Avanzamento della lettura in corso (0..1); chi ascolta può interromperla lanciando un'eccezione. */
    @Volatile var avanza: (Float) -> Unit = {}

    private class Zona(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val ang: Float, val largo: Float, val casella: String? = null) {
        val rapporto get() = (x1 - x0) / (y1 - y0)
        val l get() = (rapporto * ALTO).roundToInt().coerceIn(16, 2400)
    }
    private class Immagine(val d: IntArray, val w: Int, val h: Int)

    private val env = OrtEnvironment.getEnvironment()
    /** La memoria non basta per più lotti insieme: se ne legge uno alla volta. */
    @Volatile var unoSolo = false
    private val filetti = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 4) // un processore resta allo schermo
    // Una pagina ha centinaia di scritte: più lotti insieme, uno per processore, con la memoria riusata tra un lotto e l'altro (metà del tempo).
    private fun opzioni(n: Int, riusa: Boolean) = OrtSession.SessionOptions().apply { setIntraOpNumThreads(n); setCPUArenaAllocator(riusa); setMemoryPatternOptimization(false) }
    private val trova by lazy { env.createSession(modello("trova.onnx"), opzioni(filetti, false)) }
    private val leggi by lazy { env.createSession(modello("leggi.onnx"), opzioni(1, true)) }
    private val lettere by lazy { listOf("") + String(modello("lettere.txt"), Charsets.UTF_8).replace("\r", "").removeSuffix("\n").split("\n") + " " }

    private fun modello(nome: String) = context.assets.open("ocr/$nome").use { it.readBytes() }

    /** Le parole con la loro posizione; [gradi]: la pagina va girata; se è un po' storta si raddrizza da sola.
     *  [assaggio]: legge solo alcune scritte, quanto basta per capire se il verso è giusto. */
    fun vedi(b: Bitmap, lato: Float, gradi: Int, assaggio: Boolean = false): Vista {
        var im = ingrandita(b, lato, gradi, 0f)
        avanza(0.02f)
        var zone = zone(im)
        avanza(0.15f)
        val ang = zone.filter { it.largo > 6 && abs(it.ang) < 0.35f }.map { it.ang }.sorted()
        val storta = if (ang.size > 6) ang[ang.size / 2] else 0f
        if (abs(storta) > 0.006f) { im = ingrandita(b, lato, gradi, -storta); zone = zone(im); avanza(0.25f) }
        if (zone.size > 8 && zone.count { it.largo < 0.7f } > zone.size * 0.5) return Vista(true, emptyList(), 0.0)
        val parole = parole(im, if (assaggio) zone.filter { it.largo in 2f..12f }.take(120).filterIndexed { i, _ -> i % 5 == 0 } else zone)
        return Vista(false, parole.map { it.first }, if (parole.isEmpty()) 0.0 else parole.sumOf { it.second } / parole.size, if (abs(storta) > 0.006f) storta else 0f, im.w)
    }

    /** Le caselle di un modulo conosciuto rilette da vicino; quelle con i numeri più piccoli anche a un ingrandimento maggiore. */
    fun rileggi(b: Bitmap, v: Vista, lato: Float, gradi: Int, m: ModuloNoto.Posto): List<Pezzo> = listOf(1f, min(1.6f, 4f * max(b.width, b.height) / lato)).flatMapIndexed { i, k ->
        val im = ingrandita(b, lato * k, gradi, -v.storta)
        parole(im, ModuloNoto.ritagli(m, im.w.toDouble() / v.largo, i > 0).map { Zona(it.x0, it.y0, it.x1, it.y1, 0f, 1f, it.id) }).map { it.first }
    }

    private fun ingrandita(b: Bitmap, lato: Float, gradi: Int, storta: Float): Immagine {
        var o = b; var k = min(4f, lato / max(b.width, b.height))
        while (k < 0.6f) { // rimpicciolire a passi: niente dettagli persi
            val m = Bitmap.createScaledBitmap(o, max(1, o.width / 2), max(1, o.height / 2), true); if (o !== b) o.recycle(); o = m; k = min(4f, lato / max(o.width, o.height))
        }
        val w = o.width * k; val h = o.height * k; val girata = gradi % 180 != 0
        val g = Bitmap.createBitmap(max(1, (if (girata) h else w).toInt()), max(1, (if (girata) w else h).toInt()), Bitmap.Config.ARGB_8888)
        Canvas(g).apply {
            drawColor(Color.WHITE)
            drawBitmap(o, Matrix().apply { postScale(k, k); postTranslate(-w / 2, -h / 2); postRotate(gradi + Math.toDegrees(storta.toDouble()).toFloat()); postTranslate(g.width / 2f, g.height / 2f) }, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        if (o !== b) o.recycle()
        val d = IntArray(g.width * g.height); g.getPixels(d, 0, g.width, 0, 0, g.width, g.height)
        return Immagine(d, g.width, g.height).also { g.recycle() }
    }

    private fun spazio(n: Int): FloatBuffer = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    /** Campionamento bilineare di un rettangolo dell'immagine in un tensore BGR normalizzato. */
    private fun campiona(im: Immagine, x0: Float, y0: Float, x1: Float, y1: Float, w: Int, h: Int, media: FloatArray, dev: FloatArray, out: FloatBuffer, off: Int, passo: Int) {
        val kx = (x1 - x0) / w; val ky = (y1 - y0) / h; val area = passo * h; val d = im.d
        for (j in 0 until h) {
            val v = (y0 + (j + 0.5f) * ky - 0.5f).coerceAtMost(im.h - 1.001f).coerceAtLeast(0f); val b = v.toInt(); val fy = v - b
            for (i in 0 until w) {
                val u = (x0 + (i + 0.5f) * kx - 0.5f).coerceAtMost(im.w - 1.001f).coerceAtLeast(0f); val a = u.toInt(); val fx = u - a
                val p = b * im.w + a; val q = if (b + 1 < im.h) p + im.w else p; val r = if (a + 1 < im.w) 1 else 0
                val c0 = d[p]; val c1 = d[p + r]; val c2 = d[q]; val c3 = d[q + r]; val o = off + j * passo + i
                for (c in 0..2) {
                    val s = c * 8 // blu, verde, rosso
                    val z = (((c0 shr s) and 255) * (1 - fx) + ((c1 shr s) and 255) * fx) * (1 - fy) + (((c2 shr s) and 255) * (1 - fx) + ((c3 shr s) and 255) * fx) * fy
                    out.put(o + c * area, (z / 255 - media[c]) / dev[c])
                }
            }
        }
    }

    /** Zone di testo: macchie della mappa di probabilità, con la loro inclinazione. */
    private fun zone(im: Immagine): List<Zona> {
        val rid = min(1f, LATO / max(im.w, im.h)); val w = max(32, (im.w * rid / 32f).roundToInt() * 32); val h = max(32, (im.h * rid / 32f).roundToInt() * 32); val x = spazio(3 * w * h)
        campiona(im, 0f, 0f, im.w.toFloat(), im.h.toFloat(), w, h, floatArrayOf(0.485f, 0.456f, 0.406f), floatArrayOf(0.229f, 0.224f, 0.225f), x, 0, w)
        val p = FloatArray(w * h)
        OnnxTensor.createTensor(env, x, longArrayOf(1, 3, h.toLong(), w.toLong())).use { t -> trova.run(mapOf(trova.inputNames.first() to t)).use { (it[0] as OnnxTensor).floatBuffer.get(p) } }
        val visto = BooleanArray(w * h); val pila = IntArray(w * h); val l = mutableListOf<Zona>(); val sx = im.w.toFloat() / w; val sy = im.h.toFloat() / h
        for (i in p.indices) {
            if (visto[i] || p[i] < 0.3f) continue
            var n = 0; var t = 0; var x0 = w; var x1 = 0; var y0 = h; var y1 = 0
            var s = 0.0; var mx = 0.0; var my = 0.0; var xx = 0.0; var xy = 0.0
            pila[n++] = i; visto[i] = true
            while (t < n) {
                val k = pila[t++]; val a = k % w; val b = k / w
                s += p[k]; mx += a; my += b; xx += a.toDouble() * a; xy += a.toDouble() * b
                if (a < x0) x0 = a; if (a > x1) x1 = a; if (b < y0) y0 = b; if (b > y1) y1 = b
                if (a > 0 && !visto[k - 1] && p[k - 1] >= 0.3f) { visto[k - 1] = true; pila[n++] = k - 1 }
                if (a < w - 1 && !visto[k + 1] && p[k + 1] >= 0.3f) { visto[k + 1] = true; pila[n++] = k + 1 }
                if (b > 0 && !visto[k - w] && p[k - w] >= 0.3f) { visto[k - w] = true; pila[n++] = k - w }
                if (b < h - 1 && !visto[k + w] && p[k + w] >= 0.3f) { visto[k + w] = true; pila[n++] = k + w }
            }
            if (n < 12 * rid * rid || s / n < 0.5) continue
            val lw = (x1 - x0 + 1).toFloat(); val lh = (y1 - y0 + 1).toFloat(); val e = 0.8f * lw * lh / (lw + lh) + 0.5f; val vx = xx / n - (mx / n) * (mx / n)
            l += Zona(max(0f, (x0 - e) * sx), max(0f, (y0 - e) * sy), min(im.w.toFloat(), (x1 + 1 + e) * sx), min(im.h.toFloat(), (y1 + 1 + e) * sy), if (vx > 0) atan((xy / n - mx * my / n / n) / vx).toFloat() else 0f, lw / lh)
        }
        return l
    }

    private class Lettera(val c: String, val t: Int, var f: Int, val p: Float)

    /** Parole di ogni zona, con la posizione ricavata da dove compare ogni lettera. */
    private fun parole(im: Immagine, zone: List<Zona>): List<Pair<Pezzo, Double>> {
        val zz = zone.sortedBy { it.l }; val lotti = mutableListOf<List<Zona>>(); var i = 0
        while (i < zz.size) {
            var n = 1; while (i + n < zz.size && n < 4 && zz[i + n].l <= zz[i].l * 1.25f + 24) n++
            lotti += zz.subList(i, i + n); i += n
        }
        leggi; lettere // caricati una volta sola, prima di dividere il lavoro
        val squadra = Executors.newFixedThreadPool(if (unoSolo) 1 else filetti) { r -> Thread { Process.setThreadPriority(4); r.run() } }
        try {
            // i più lunghi per primi: alla fine nessuno resta ad aspettare l'ultimo
            val attese = lotti.reversed().map { g -> squadra.submit<List<Pair<Pezzo, Double>>> { lotto(im, g) } }
            return attese.flatMapIndexed { k, f ->
                while (true) {
                    avanza(0.25f + 0.75f * k / attese.size) // qui si può annullare
                    try { return@flatMapIndexed f.get(250, TimeUnit.MILLISECONDS) } catch (_: TimeoutException) { } catch (e: ExecutionException) { throw e.cause ?: e }
                }
                @Suppress("UNREACHABLE_CODE") emptyList()
            }
        } finally { squadra.shutdownNow() }
    }

    private fun lotto(im: Immagine, g: List<Zona>): List<Pair<Pezzo, Double>> {
        val out = mutableListOf<Pair<Pezzo, Double>>(); val mezzo = floatArrayOf(0.5f, 0.5f, 0.5f); val n = g.size
        val w = max(48, ceil(g.last().l / 8f).toInt() * 8); val area = 3 * ALTO * w; val x = spazio(n * area)
        g.forEachIndexed { k, z -> campiona(im, z.x0, z.y0, z.x1, z.y1, min(w, z.l), ALTO, mezzo, mezzo, x, k * area, w) }
        var passi = 0; var classi = 0; var d = FloatArray(0)
        OnnxTensor.createTensor(env, x, longArrayOf(n.toLong(), 3, ALTO.toLong(), w.toLong())).use { t ->
            leggi.run(mapOf(leggi.inputNames.first() to t)).use { r -> val o = r[0] as OnnxTensor; passi = o.info.shape[1].toInt(); classi = o.info.shape[2].toInt(); d = FloatArray(n * passi * classi); o.floatBuffer.get(d) }
        }
        g.forEachIndexed { k, z ->
            fun pos(t: Int) = z.x0 + t.toFloat() * w / passi / z.l * (z.x1 - z.x0)
            val car = mutableListOf<Lettera>(); var prima = 0
            for (t in 0 until passi) {
                val o = (k * passi + t) * classi; var m = 0; for (c in 1 until classi) if (d[o + c] > d[o + m]) m = c
                if (m != 0) { if (m != prima) car += Lettera(lettere.getOrElse(m) { " " }, t, t, d[o + m]) else car.last().f = t }
                prima = m
            }
            val h = z.y1 - z.y0; val marg = h * 0.16f; val s = StringBuilder(); var a = 0; var b = 0; var p = 0.0
            fun chiudi() {
                if (s.isNotEmpty()) { val testo = pulita(s.toString()); if (testo.any { it.isLetterOrDigit() }) out += Pezzo(testo, max(z.x0, pos(a) - h * 0.1f), z.y0 + marg, min(z.x1, pos(b + 1) + h * 0.1f), z.y1 - marg, z.casella) to p / s.length }
                s.clear(); p = 0.0
            }
            for (q in car) {
                if (q.c.isBlank()) { chiudi(); continue }
                if (s.isNotEmpty() && pos(q.t) - pos(b + 1) > h * 0.75f) chiudi()
                if (s.isEmpty()) a = q.t
                s.append(q.c); b = q.f; p += q.p
            }
            chiudi()
        }
        return out
    }

    private companion object {
        const val ALTO = 48
        /** Per trovare le scritte basta una copia ridotta: a pagina intera la memoria non basta a molti telefoni. */
        const val LATO = 1664f
        val BORDI = Regex("""^[|\[\](){}!'"`_]+|[|\[\]{}!'"`_]+$""")
        val CHIUSA = Regex("""^([^()]*)\)$""")
        val IMPORTO = Regex("""^[ijlI]?(-?\d{1,3}(?:[.,]\d{3})*[.,]\d{2}[-+]?)[a-zI]?$""")
        /** Toglie i resti delle righe della tabella letti come parentesi, barre o lettere attaccate a un importo. */
        fun pulita(t: String): String { val s = t.replace(BORDI, "").replace(CHIUSA, "$1"); return IMPORTO.matchEntire(s)?.groupValues?.get(1) ?: s }
    }
}
