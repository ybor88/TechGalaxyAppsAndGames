// Naviga lo Stesso! Android — lo zaino: le copie delle pagine visitate, solo su questo telefono. © Roberto Di Flumeri
package com.navigalostesso.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Ogni pagina è un file .mht (testo, immagini e stile insieme) più una riga nell'elenco. Quelle fissate non si cancellano da sole. */
object Zaino {
    private const val MASSIMO = 120 // pagine salvate da sole, oltre a quelle fissate
    private const val PESO = 400_000_000L
    private lateinit var dir: File
    private val lista = LinkedHashMap<String, JSONObject>()
    private val coda = LinkedHashSet<String>()

    @Synchronized fun apri(c: Context) {
        if (::dir.isInitialized) return
        dir = File(c.filesDir, "pagine").apply { mkdirs() }
        val o = try { JSONObject(File(dir, "elenco.json").readText()) } catch (e: Exception) { JSONObject() }
        val p = o.optJSONArray("pagine") ?: JSONArray(); for (i in 0 until p.length()) p.getJSONObject(i).let { if (file(it.getString("id")).exists()) lista[it.getString("id")] = it }
        val q = o.optJSONArray("coda") ?: JSONArray(); for (i in 0 until q.length()) coda.add(q.getString(i))
    }

    fun rete(c: Context): Boolean {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        return cm.getNetworkCapabilities(cm.activeNetwork ?: return false)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    /** Stesso indirizzo anche se cambiano #ancora, www, http/https, barra finale o codici di provenienza. */
    fun id(url: String): String {
        val u = url.substringBefore('#').removePrefix("https://").removePrefix("http://").removePrefix("www.").removePrefix("m.")
        val q = u.substringAfter('?', "").split('&').filter { it.isNotEmpty() && !it.startsWith("utm_") && !it.startsWith("fbclid") && !it.startsWith("gclid") }.joinToString("&")
        val base = u.substringBefore('?').trimEnd('/') + if (q.isEmpty()) "" else "?$q"
        return java.security.MessageDigest.getInstance("SHA-256").digest(base.toByteArray()).take(12).joinToString("") { "%02x".format(it) }
    }

    fun file(id: String) = File(dir, "$id.mht")
    @Synchronized fun trova(url: String): JSONObject? = lista[id(url)]
    @Synchronized fun voce(id: String): JSONObject? = lista[id]

    @Synchronized fun salvata(url: String, titolo: String, fissa: Boolean) {
        val k = id(url); val prima = lista.remove(k)
        lista[k] = JSONObject().put("id", k).put("u", url).put("t", titolo.ifBlank { url }).put("q", System.currentTimeMillis()).put("b", file(k).length()).put("f", fissa || prima?.optBoolean("f") == true)
        coda.remove(url)
        var n = lista.values.count { !it.optBoolean("f") }; var peso = lista.values.sumOf { it.optLong("b") }
        for (v in lista.values.toList()) { if (n <= MASSIMO && peso <= PESO) break; if (v.optBoolean("f") || v.getString("id") == k) continue; file(v.getString("id")).delete(); lista.remove(v.getString("id")); n--; peso -= v.optLong("b") }
        scrivi()
    }

    @Synchronized fun togli(id: String) { file(id).delete(); lista.remove(id); scrivi() }
    @Synchronized fun fissa(id: String, si: Boolean) { lista[id]?.put("f", si); scrivi() }
    @Synchronized fun accoda(url: String) { if (url.startsWith("http")) { coda.add(url); scrivi() } }
    @Synchronized fun scorda(url: String) { coda.remove(url); scrivi() }
    @Synchronized fun inCoda() = coda.toList()
    @Synchronized fun tutto(): JSONObject = JSONObject().put("pagine", JSONArray(lista.values.reversed())).put("coda", JSONArray(coda.toList()))

    private fun scrivi() { val t = File(dir, "elenco.tmp"); t.writeText(JSONObject().put("pagine", JSONArray(lista.values.toList())).put("coda", JSONArray(coda.toList())).toString()); t.renameTo(File(dir, "elenco.json")) }
}
