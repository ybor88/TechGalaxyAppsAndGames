// Ripara e Pulisci! Android — ricerca ed eliminazione dei file. © Roberto Di Flumeri
// Nessun file viene toccato senza una scelta esplicita: si può eliminare solo ciò che è uscito dall'ultima ricerca,
// e di ogni gruppo di doppioni resta sempre almeno una copia.
package com.riparapulisci.app

import android.os.Environment
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest

class Pulizia(private val passo: (Int, Long, String) -> Unit) {

    private data class Voce(val f: File, val b: Long, val t: Long)

    private val trovati = HashMap<String, String>() // percorso -> gruppo di doppioni ("" se non è un doppione)
    private val gruppi = HashMap<String, MutableSet<String>>() // doppioni: gruppo -> copie ancora presenti
    private val vuote = HashSet<String>()
    @Volatile var ferma = false

    fun cerca(): JSONObject {
        ferma = false; trovati.clear(); gruppi.clear(); vuote.clear()
        val radice = Environment.getExternalStorageDirectory()
        val tutti = ArrayList<Voce>()
        val cartelleVuote = ArrayList<File>()
        var byte = 0L
        var avviso = 0L
        fun entra(d: File, liv: Int): Boolean { // vero se la cartella contiene almeno un file
            if (ferma || liv > 14) return true
            val figli = d.listFiles() ?: return true
            var pieno = false
            for (f in figli) {
                if (ferma) return true
                if (f.isDirectory) {
                    if (protetta(f, radice)) { pieno = true; continue }
                    if (java.nio.file.Files.isSymbolicLink(f.toPath())) { pieno = true; continue }
                    if (entra(f, liv + 1)) pieno = true
                } else {
                    pieno = true
                    val v = Voce(f, f.length(), f.lastModified())
                    tutti.add(v); byte += v.b
                    val ora = System.currentTimeMillis()
                    if (ora - avviso > 180) { avviso = ora; passo(tutti.size, byte, d.name) }
                }
            }
            if (!pieno && liv > 1) cartelleVuote.add(d)
            return pieno
        }
        entra(radice, 0)

        val ora = System.currentTimeMillis()
        val giorno = 86_400_000L
        val usati = HashSet<String>()
        fun prendi(filtro: (Voce) -> Boolean) = tutti.filter { it.f.path !in usati && filtro(it) }.sortedByDescending { it.b }.also { l -> l.forEach { usati.add(it.f.path) } }

        val temporanei = prendi { v ->
            val n = v.f.name.lowercase(); val p = v.f.path.lowercase()
            ora - v.t > giorno && (n.endsWith(".tmp") || n.endsWith(".temp") || n.endsWith(".crdownload") || n.endsWith(".part") || n.endsWith(".log") || p.contains("/.thumbnails/") || n == "thumbs.db" || n == ".ds_store")
        }
        val pacchetti = prendi { it.f.extension.lowercase() in setOf("apk", "xapk", "apks") }
        val doppi = doppioni(tutti.filter { it.f.path !in usati && it.b >= 20_000 })
        doppi.forEach { g -> g.drop(1).forEach { usati.add(it.f.path) } }
        val primi = doppi.mapTo(HashSet()) { it[0].f.path }
        val schermate = prendi { v -> v.f.path !in primi && ora - v.t > 60 * giorno && v.f.path.contains("screenshot", true) }
        val grandi = prendi { it.f.path !in primi && it.b >= 50_000_000 }
        val scaricati = prendi { v -> v.f.path !in primi && ora - v.t > 90 * giorno && v.f.path.startsWith(radice.path + "/Download/") }

        val out = JSONArray()
        out.put(blocco("doppi", doppi.flatMapIndexed { i, g -> g.map { voce(it, "g$i", radice) } }))
        doppi.forEachIndexed { i, g -> gruppi["g$i"] = g.mapTo(HashSet()) { it.f.path } }
        for ((id, l) in listOf("temp" to temporanei, "apk" to pacchetti, "schermate" to schermate, "grandi" to grandi, "download" to scaricati))
            out.put(blocco(id, l.take(MASSIMO).map { voce(it, "", radice) }))
        cartelleVuote.forEach { vuote.add(it.path); trovati[it.path] = "" }
        out.put(blocco("vuote", cartelleVuote.take(MASSIMO).map { JSONObject().put("p", it.path).put("n", it.name).put("d", dove(it, radice)).put("b", 0).put("t", it.lastModified()) }))
        return JSONObject().put("gruppi", out).put("letti", tutti.size).put("byte", byte).put("fermata", ferma)
    }

    /** Elimina i percorsi scelti e dice, uno per uno, che cosa è andato a buon fine. */
    fun elimina(scelti: JSONArray): JSONObject {
        var liberi = 0L
        val fatti = JSONArray(); val saltati = JSONArray()
        for (i in 0 until scelti.length()) {
            val p = scelti.getString(i); val g = trovati[p]
            val f = File(p)
            if (g == null || !f.exists()) { saltati.put(p); continue }
            if (p in vuote) { if (f.list()?.isEmpty() == true && f.delete()) fatti.put(p) else saltati.put(p); continue }
            if (g.isNotEmpty()) { // mai l'ultima copia di un doppione
                val resto = gruppi[g].orEmpty().filter { it != p && File(it).exists() }
                if (resto.isEmpty()) { saltati.put(p); continue }
            }
            val b = f.length()
            if (f.delete()) { liberi += b; fatti.put(p); gruppi[g]?.remove(p); trovati.remove(p) } else saltati.put(p)
        }
        return JSONObject().put("liberi", liberi).put("fatti", fatti).put("saltati", saltati)
    }

    fun conosce(p: String) = p in trovati

    private fun protetta(f: File, radice: File): Boolean {
        val p = f.path.removePrefix(radice.path)
        return p.equals("/Android", true) || p.contains("/WhatsApp/Databases", true) || p.contains("/Backups", true)
    }

    /** Stessa dimensione, poi stesso inizio e fine, poi stessa impronta completa. La copia da tenere è la prima: la più vecchia. */
    private fun doppioni(l: List<Voce>): List<List<Voce>> {
        val out = ArrayList<List<Voce>>()
        val candidati = l.groupBy { it.b }.values.filter { it.size > 1 }
        candidati.forEachIndexed { n, stessa ->
            if (ferma) return out
            if (n % 8 == 0) passo(-1, n.toLong() * 100 / candidati.size, "")
            stessa.groupBy { impronta(it.f, false) }.filterKeys { it.isNotEmpty() }.values.filter { it.size > 1 }.forEach { simili ->
                simili.groupBy { impronta(it.f, true) }.filterKeys { it.isNotEmpty() }.values.filter { it.size > 1 }.forEach { g -> out.add(g.sortedBy { it.t }) }
            }
        }
        return out.sortedByDescending { it[0].b * (it.size - 1) }.take(400)
    }

    private fun impronta(f: File, tutta: Boolean): String = try {
        val md = MessageDigest.getInstance("SHA-256")
        if (tutta) f.inputStream().use { s -> val buf = ByteArray(1 shl 17); while (!ferma) { val n = s.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
        else RandomAccessFile(f, "r").use { r ->
            val buf = ByteArray(8192); var n = r.read(buf); if (n > 0) md.update(buf, 0, n)
            if (r.length() > 16384) { r.seek(r.length() - 8192); n = r.read(buf); if (n > 0) md.update(buf, 0, n) }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    } catch (e: Exception) { "" }

    private fun dove(f: File, radice: File) = (f.parentFile?.path ?: "").removePrefix(radice.path).trim('/').ifEmpty { "Memoria" }
    private fun voce(v: Voce, g: String, radice: File): JSONObject { trovati[v.f.path] = g; return JSONObject().put("p", v.f.path).put("n", v.f.name).put("d", dove(v.f, radice)).put("b", v.b).put("t", v.t).put("g", g) }
    private fun blocco(id: String, l: List<JSONObject>) = JSONObject().put("id", id).put("file", JSONArray(l))

    companion object { private const val MASSIMO = 800 }
}
