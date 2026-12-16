// Parly — motore di conversazione: IA gratuita tramite il server AIForge, oppure dialoghi preparati. © Roberto Di Flumeri
package com.parly.app.dati

import com.parly.app.i18n.L10n
import com.parly.app.i18n.tr
import com.parly.app.dominio.CorrettoreBase
import com.parly.app.dominio.DivisoreFrasi
import com.parly.app.dominio.Livello
import com.parly.app.dominio.ParolaNuova
import com.parly.app.dominio.Parlato
import com.parly.app.dominio.Prompt
import com.parly.app.dominio.Revisione
import com.parly.app.dominio.Scenario
import com.parly.app.dominio.Turno
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Errore da mostrare all'utente, già in italiano. */
class ErroreIA(messaggio: String) : Exception(messaggio)

interface MotoreIA {
    /** Risposta del robot. [suFrase] riceve ogni frase appena è pronta, per farla leggere subito. */
    suspend fun rispondi(scenario: Scenario, livello: Livello, storia: List<Turno>, suFrase: (String) -> Unit): String

    /** Correzione di fine sessione. */
    suspend fun correggi(livello: Livello, storia: List<Turno>): Revisione
}

/**
 * Conversazione gratuita: il telefono parla solo con il server AIForge, che usa un'IA gratuita
 * e applica un limite giornaliero. Finite le risposte gratuite del giorno si continua in modalità demo.
 */
class MotoreServer(private val dispositivo: String) : MotoreIA {

    private val demo = MotoreDemo()
    @Volatile private var limiteRaggiunto = false

    override suspend fun rispondi(
        scenario: Scenario, livello: Livello, storia: List<Turno>, suFrase: (String) -> Unit,
    ): String {
        if (limiteRaggiunto) return demo.rispondi(scenario, livello, storia, suFrase)
        val testo = withContext(Dispatchers.IO) {
            chiama("chat", Prompt.conversazione(scenario, livello), messaggi(storia))
        }
        val risposta = if (testo.isBlank()) "Let's talk about something else. What did you do last weekend?" else Parlato.perVoce(testo)
        // Risposta intera in un colpo: la dividiamo in frasi per la voce come in streaming
        DivisoreFrasi().let { d -> (d.aggiungi("$risposta ") + listOfNotNull(d.chiudi())).forEach { suFrase(Parlato.perVoce(it)) } }
        return risposta
    }

    override suspend fun correggi(livello: Livello, storia: List<Turno>): Revisione {
        if (storia.none { it.utente }) return Revisione.VUOTA
        if (limiteRaggiunto) return demo.correggi(livello, storia)
        val testo = try {
            withContext(Dispatchers.IO) {
                chiama("correct", Prompt.correzione(livello), listOf("user" to Prompt.trascrizione(storia)))
            }
        } catch (e: ErroreIA) {
            if (limiteRaggiunto) return demo.correggi(livello, storia) else throw e
        }
        return Revisione.daTesto(testo) ?: throw ErroreIA(tr("The correction didn't arrive in a readable format. Try again.", "La correzione non è arrivata in un formato leggibile. Riprova."))
    }

    /** Messaggi alterni che iniziano e finiscono con l'utente. */
    private fun messaggi(storia: List<Turno>): List<Pair<String, String>> {
        val out = mutableListOf("user" to "(The call starts. Greet me and open the conversation.)")
        var ultimoUtente = true
        for (t in storia) {
            if (t.utente == ultimoUtente) out += if (t.utente) "assistant" to "Mm-hm." else "user" to "(silence)"
            out += (if (t.utente) "user" else "assistant") to t.testo
            ultimoUtente = t.utente
        }
        if (!ultimoUtente) out += "user" to "(silence)"
        return out
    }

    private fun chiama(modo: String, sistema: String, messaggi: List<Pair<String, String>>): String {
        val corpo = JSONObject()
            .put("device", dispositivo)
            .put("mode", modo)
            .put("system", sistema)
            .put("messages", JSONArray().apply { messaggi.forEach { (r, c) -> put(JSONObject().put("role", r).put("content", c)) } })
        val conn = try {
            (URL(INDIRIZZO).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 70_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept-Language", L10n.lang)
                outputStream.use { it.write(corpo.toString().toByteArray()) }
            }
        } catch (e: Exception) {
            throw ErroreIA(tr("Connection failed. Check your internet and try again.", "Connessione non riuscita. Controlla internet e riprova."))
        }
        try {
            val codice = conn.responseCode
            val testo = (if (codice in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(testo) }.getOrNull()
            if (codice == 429 && json?.optBoolean("limit") == true) {
                limiteRaggiunto = true
                throw ErroreIA(tr("You've used all of today's free conversations. It starts again tomorrow!", json.optString("error")) + tr(" From now on you'll continue with prepared dialogues.", " Da ora continui con i dialoghi preparati."))
            }
            if (codice != 200 || json == null || !json.optBoolean("ok")) {
                throw ErroreIA(json?.optString("error")?.takeIf { it.isNotBlank() && L10n.isIt } ?: tr("The free service isn't responding. Try again shortly.", "Il servizio gratuito non risponde. Riprova tra poco."))
            }
            return json.optString("text")
        } catch (e: ErroreIA) {
            throw e
        } catch (e: Exception) {
            throw ErroreIA(tr("Connection failed. Check your internet and try again.", "Connessione non riuscita. Controlla internet e riprova."))
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val INDIRIZZO = "https://www.aiforge-community.it/api/parly/chat"
    }
}

/** Modalità demo: battute preparate per scenario e correttore di base. Funziona offline. */
class MotoreDemo : MotoreIA {
    override suspend fun rispondi(
        scenario: Scenario, livello: Livello, storia: List<Turno>, suFrase: (String) -> Unit,
    ): String {
        delay(450)
        val ultimo = storia.lastOrNull { it.utente }?.testo.orEmpty()
        val risposteRobot = storia.count { !it.utente }
        val testo = when {
            Parlato.nonHaCapito(ultimo) -> storia.lastOrNull { !it.utente }?.testo ?: scenario.apertura
            risposteRobot - 1 < scenario.demo.size -> scenario.demo[(risposteRobot - 1).coerceAtLeast(0)]
            else -> "That was great practice! Shall we finish here? Tap the red button to see your results."
        }
        DivisoreFrasi().let { d -> (d.aggiungi("$testo ") + listOfNotNull(d.chiudi())).forEach(suFrase) }
        return testo
    }

    override suspend fun correggi(livello: Livello, storia: List<Turno>): Revisione {
        delay(300)
        val errori = CorrettoreBase.correggi(storia.filter { it.utente }.map { it.testo })
        val commento = if (errori.isEmpty()) {
            tr("Great job! No typical mistakes found. Today's check is a simple one because you've used up your free conversations: tomorrow the full AI correction is back.", "Ottimo lavoro! Nessun errore tipico trovato. Oggi il controllo è semplice perché hai finito le conversazioni gratuite: domani torna la correzione completa con l'IA.")
        } else {
            tr("Well done, you kept the conversation going! Review the corrected sentences below: these are very common mistakes for Italian speakers.", "Bravo, hai tenuto la conversazione! Ripassa le frasi corrette qui sotto: sono errori molto comuni per chi parla italiano.")
        }
        return Revisione(errori, PAROLE_DEMO, commento)
    }

    companion object {
        val PAROLE_DEMO get() = listOf(
            ParolaNuova("to look forward to", tr("to be eager for something", "non vedere l'ora di"), "I'm looking forward to the meeting."),
            ParolaNuova("to sort out", tr("to fix, to resolve", "risolvere, sistemare"), "Let's sort out the problem today."),
            ParolaNuova("on the way", tr("coming, on its way", "in arrivo, per strada"), "Your order is on the way."),
        )
    }
}
