// CookForge — collegamento al server AIForge (www.aiforge-community.it/api). © Roberto Di Flumeri
// Account, ricette e community sono sul server AIForge; l'IA è gratuita e passa sempre dal server.
package com.cookforge.app.dati

import com.cookforge.app.i18n.tr
import com.cookforge.app.i18n.L10n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

class ErroreApi(messaggio: String, val codice: Int = 0, val serveAccesso: Boolean = false) : Exception(messaggio)

class Api(private val archivio: Archivio) {
    companion object {
        val SERVER: String = com.cookforge.app.BuildConfig.SERVER
        private val BASE = "$SERVER/api"
    }

    private fun q(s: String) = URLEncoder.encode(s, "UTF-8")

    // ---------- Account AIForge ----------

    suspend fun accedi(email: String, password: String): Utente {
        val r = richiesta("POST", "/auth/login", JSONObject().put("email", email.trim()).put("password", password).put("device", "CookForge Android"))
        return salvaSessione(r)
    }

    suspend fun registrati(nome: String, email: String, password: String): Utente {
        val r = richiesta(
            "POST", "/auth/register",
            JSONObject().put("name", nome.trim()).put("email", email.trim()).put("password", password).put("password_confirm", password)
                .put("terms", true).put("device", "CookForge Android"),
        )
        return salvaSessione(r)
    }

    private fun salvaSessione(r: JSONObject): Utente {
        val u = Lettore.utente(r.getJSONObject("user"))
        archivio.salvaSessione(r.getString("token"), u)
        return u
    }

    suspend fun esci() {
        runCatching { richiesta("POST", "/auth/logout", JSONObject()) }
        archivio.esci()
    }

    // ---------- Community ----------

    suspend fun home(): Pair<List<Ricetta>, List<Ricetta>> {
        val r = richiesta("GET", "/cookforge/home")
        return Lettore.ricette(r.optJSONArray("weekly")) to Lettore.ricette(r.optJSONArray("recent"))
    }

    suspend fun cerca(testo: String = "", ingredienti: List<String> = emptyList(), tag: String = "", ordine: String = "new"): List<Ricetta> {
        val r = richiesta("GET", "/cookforge/recipes?q=${q(testo)}&ingredients=${q(ingredienti.joinToString(","))}&tag=${q(tag)}&sort=$ordine")
        return Lettore.ricette(r.optJSONArray("recipes"))
    }

    suspend fun ricetta(id: Int): Pair<Ricetta, List<Commento>> {
        val r = richiesta("GET", "/cookforge/recipes/$id")
        return Lettore.ricetta(r.getJSONObject("recipe")) to Lettore.commenti(r.optJSONArray("comments"))
    }

    suspend fun autore(id: Int): AutoreProfilo = Lettore.profilo(richiesta("GET", "/cookforge/authors/$id"))

    suspend fun mie(): Pair<List<Ricetta>, List<Ricetta>> {
        val r = richiesta("GET", "/cookforge/mine")
        return Lettore.ricette(r.optJSONArray("recipes")) to Lettore.ricette(r.optJSONArray("favorites"))
    }

    /** Pubblica o aggiorna una ricetta, con la foto facoltativa (JPEG già compresso). */
    suspend fun pubblica(b: Bozza, foto: ByteArray?): Ricetta {
        val r = multipart("/cookforge/recipes", mapOf("recipe" to Lettore.json(b).toString()), foto?.let { "photo" to it })
        return Lettore.ricetta(r.getJSONObject("recipe"))
    }

    suspend fun elimina(id: Int) { richiesta("POST", "/cookforge/recipes/$id/delete", JSONObject()) }

    /** Mi piace / preferito: restituisce il nuovo stato. */
    suspend fun interruttore(id: Int, cosa: String): Pair<Boolean, Int> {
        val r = richiesta("POST", "/cookforge/recipes/$id/$cosa", JSONObject())
        return r.optBoolean("on") to r.optInt("likes")
    }

    suspend fun cucinata(id: Int): Pair<Int, String> {
        val r = richiesta("POST", "/cookforge/recipes/$id/cooked", JSONObject())
        return r.optInt("cooked") to r.optString("message")
    }

    suspend fun commenta(id: Int, testo: String): List<Commento> =
        Lettore.commenti(richiesta("POST", "/cookforge/recipes/$id/comments", JSONObject().put("body", testo.trim())).optJSONArray("comments"))

    suspend fun eliminaCommento(id: Int) { richiesta("POST", "/cookforge/comments/$id/delete", JSONObject()) }

    // ---------- Web, codice a barre, IA ----------

    suspend fun web(ingredienti: List<String>): Pair<List<RicettaWeb>, String> {
        val r = richiesta("GET", "/cookforge/web?ingredients=${q(ingredienti.joinToString(","))}")
        return Lettore.ricetteWeb(r.optJSONArray("recipes")) to r.optString("google")
    }

    suspend fun codiceABarre(codice: String): Prodotto = Lettore.prodotto(richiesta("GET", "/cookforge/barcode/${q(codice)}").getJSONObject("product"))

    suspend fun ricettaIa(ingredienti: List<String>, tag: List<String>, nota: String): Bozza {
        val corpo = JSONObject().put("device", archivio.idDispositivo()).put("ingredients", JSONArray(ingredienti)).put("tags", JSONArray(tag)).put("note", nota)
        return Lettore.bozzaIa(richiesta("POST", "/cookforge/ai/recipe", corpo, timeout = 90_000).getJSONObject("recipe"))
    }

    suspend fun ingredientiDaFoto(jpeg: ByteArray): List<String> {
        val corpo = JSONObject().put("device", archivio.idDispositivo()).put("image", android.util.Base64.encodeToString(jpeg, android.util.Base64.NO_WRAP))
        return Lettore.stringhe(richiesta("POST", "/cookforge/ai/vision", corpo, timeout = 90_000).optJSONArray("ingredients"))
    }

    // ---------- HTTP ----------

    private suspend fun richiesta(metodo: String, percorso: String, corpo: JSONObject? = null, timeout: Int = 30_000): JSONObject =
        withContext(Dispatchers.IO) {
            val c = (URL(BASE + percorso).openConnection() as HttpURLConnection).apply {
                requestMethod = metodo
                connectTimeout = 15_000
                readTimeout = timeout
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Accept-Language", L10n.lang)
                archivio.token()?.let { setRequestProperty("Authorization", "Bearer $it") }
                if (corpo != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }
            try {
                if (corpo != null) c.outputStream.use { it.write(corpo.toString().toByteArray()) }
                leggi(c)
            } catch (e: ErroreApi) {
                throw e
            } catch (e: Exception) {
                throw ErroreApi(tr("No connection or slow connection. Check the internet and try again.", "Connessione assente o lenta. Controlla internet e riprova."))
            } finally {
                c.disconnect()
            }
        }

    private suspend fun multipart(percorso: String, campi: Map<String, String>, file: Pair<String, ByteArray>?): JSONObject =
        withContext(Dispatchers.IO) {
            val confine = "----CookForge" + UUID.randomUUID().toString().replace("-", "")
            val corpo = ByteArrayOutputStream()
            fun scrivi(s: String) = corpo.write(s.toByteArray())
            campi.forEach { (k, v) ->
                scrivi("--$confine\r\nContent-Disposition: form-data; name=\"$k\"\r\n\r\n$v\r\n")
            }
            file?.let { (nome, dati) ->
                scrivi("--$confine\r\nContent-Disposition: form-data; name=\"$nome\"; filename=\"foto.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n")
                corpo.write(dati)
                scrivi("\r\n")
            }
            scrivi("--$confine--\r\n")
            val c = (URL(BASE + percorso).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Accept-Language", L10n.lang)
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$confine")
                archivio.token()?.let { setRequestProperty("Authorization", "Bearer $it") }
            }
            try {
                c.outputStream.use { it.write(corpo.toByteArray()) }
                leggi(c)
            } catch (e: ErroreApi) {
                throw e
            } catch (e: Exception) {
                throw ErroreApi(tr("No connection or slow connection. Check the internet and try again.", "Connessione assente o lenta. Controlla internet e riprova."))
            } finally {
                c.disconnect()
            }
        }

    private fun leggi(c: HttpURLConnection): JSONObject {
        val codice = c.responseCode
        val testo = (if (codice in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        val json = runCatching { JSONObject(testo) }.getOrNull()
        if (codice !in 200..299 || json == null || !json.optBoolean("ok", false)) {
            if (codice == 401) archivio.esci()
            val msg = json?.optString("error")?.takeIf { it.isNotBlank() } ?: when (codice) {
                404 -> tr("Not found.", "Non trovato.")
                429 -> tr("Too many requests: try again later.", "Troppe richieste: riprova più tardi.")
                in 500..599 -> tr("The server is not responding. Try again shortly.", "Il server non risponde. Riprova tra poco.")
                else -> tr("Something went wrong (error $codice).", "Qualcosa non ha funzionato (errore $codice).")
            }
            throw ErroreApi(msg, codice, codice == 401 || json?.optBoolean("login") == true)
        }
        return json
    }
}
