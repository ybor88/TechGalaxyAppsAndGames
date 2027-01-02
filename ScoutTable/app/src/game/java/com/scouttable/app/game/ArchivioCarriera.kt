// Copyright © Roberto Di Flumeri
package com.scouttable.app.game

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import com.scouttable.app.data.drive.ArchivioGioco
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/**
 * La carriera dentro il backup dell'app: carriere, foto del volto, squadre caricate e partita sospesa.
 * Vivono nella memoria della pagina del gioco: per esportarle si apre la stessa pagina, invisibile; quelle
 * importate aspettano in un file e il gioco le rimette al loro posto appena si apre (vedi index.html).
 */
class ArchivioCarriera : ArchivioGioco {

    override suspend fun leggi(context: Context): String? {
        // Importate ma gioco non ancora aperto: sono loro i dati più recenti.
        val attesa = fileImportato(context)
        if (attesa.exists()) return withContext(Dispatchers.IO) { attesa.readText() }
        val json = withContext(Dispatchers.Main) { dallaPagina(context.applicationContext) }
            ?: error("Non riesco a leggere la carriera: riprova.")
        return json.takeIf { JSONObject(it).length() > 0 }
    }

    override suspend fun scrivi(context: Context, json: String) = withContext(Dispatchers.IO) {
        val dati = JSONObject(json) // se è rovinato si ferma qui, senza toccare niente
        require(dati.keys().asSequence().all { it.startsWith("stg_") }) { "Carriera non valida nel backup." }
        val file = fileImportato(context)
        val prima = File(file.path + ".tmp")
        prima.writeText(json)
        file.delete()
        check(prima.renameTo(file)) { "Non riesco a salvare la carriera." }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun dallaPagina(context: Context): String? = withTimeoutOrNull(20_000) {
        suspendCancellableCoroutine { esito ->
            val web = WebView(context)
            web.settings.javaScriptEnabled = true
            web.settings.domStorageEnabled = true
            web.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    view.evaluateJavascript(LEGGI) { r ->
                        // La risposta è una stringa JSON dentro una stringa JSON.
                        val testo = runCatching { JSONArray("[$r]").getString(0) }.getOrNull()
                        if (esito.isActive) esito.resume(testo)
                        view.destroy()
                    }
                }
            }
            esito.invokeOnCancellation { web.post { web.destroy() } }
            web.loadDataWithBaseURL("$ORIGINE/assets/game/", "<!doctype html><title>-</title>", "text/html", "utf-8", null)
        }
    }

    companion object {
        const val ORIGINE = "https://appassets.androidplatform.net"

        fun fileImportato(context: Context) = File(context.filesDir, "carriera_importata.json")

        // Solo ciò che l'utente ha creato: niente impostazioni grafiche né stemmi scaricati, che si rifanno da soli.
        private const val LEGGI = """(function () {
            var o = {}, K = ['stg_carriere', 'stg_squadre', 'stg_loghi', 'stg_partita', 'stg_scelta', 'stg_tornei', 'stg_albo'], n = 0;
            try { n = (JSON.parse(localStorage.getItem('stg_carriere')) || { lista: [] }).lista.length; } catch (e) { n = 0; }
            var s = localStorage.getItem('stg_squadre');
            if (!n && (!s || s === '[]')) return '{}';
            for (var i = 0; i < localStorage.length; i++) { var k = localStorage.key(i); if (K.indexOf(k) >= 0 || k.indexOf('stg_foto_') === 0) o[k] = localStorage.getItem(k); }
            return JSON.stringify(o);
        })()"""
    }
}
