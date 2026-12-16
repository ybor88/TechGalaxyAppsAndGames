// Parly — dati salvati sul telefono (impostazioni, minuti, parole, sessioni). © Roberto Di Flumeri
package com.parly.app.dati

import com.parly.app.i18n.tr
import android.content.Context
import com.parly.app.dominio.Livello
import com.parly.app.dominio.ParolaRipasso
import com.parly.app.dominio.Revisione
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

enum class Accento(private val etichettaEn: String, private val etichettaIt: String, val locale: String) {
    UK("British English", "Inglese britannico", "en-GB"),
    US("American English", "Inglese americano", "en-US");

    val etichetta: String get() = tr(etichettaEn, etichettaIt)
}

data class Impostazioni(
    val nome: String = "",
    val livello: Livello = Livello.B1,
    val accento: Accento = Accento.UK,
    val obiettivoMinuti: Int = 10,
    val configurato: Boolean = false,
    val promemoria: Boolean = true,
    val oraPromemoria: Int = 19,
)

data class SessioneSalvata(
    val data: LocalDate,
    val scenarioId: String,
    val secondi: Int,
    val battute: Int,
    val revisione: Revisione,
)

class Archivio(context: Context) {
    private val prefs = context.getSharedPreferences("parly", Context.MODE_PRIVATE)

    /** Codice casuale e anonimo di questo telefono: serve solo al limite giornaliero del servizio gratuito. */
    fun idDispositivo(): String = prefs.getString("dispositivo", null) ?: java.util.UUID.randomUUID().toString().also {
        prefs.edit().putString("dispositivo", it).apply()
    }

    fun impostazioni() = Impostazioni(
        nome = prefs.getString("nome", "") ?: "",
        livello = Livello.da(prefs.getString("livello", null)),
        accento = Accento.entries.firstOrNull { it.name == prefs.getString("accento", null) } ?: Accento.UK,
        obiettivoMinuti = prefs.getInt("obiettivo", 10),
        configurato = prefs.getBoolean("configurato", false),
        promemoria = prefs.getBoolean("promemoria", true),
        oraPromemoria = prefs.getInt("oraPromemoria", 19),
    )

    fun salva(i: Impostazioni) = prefs.edit()
        .putString("nome", i.nome.trim())
        .putString("livello", i.livello.codice)
        .putString("accento", i.accento.name)
        .putInt("obiettivo", i.obiettivoMinuti)
        .remove("chiave") // chiave API delle versioni precedenti: non serve più
        .putBoolean("configurato", i.configurato)
        .putBoolean("promemoria", i.promemoria)
        .putInt("oraPromemoria", i.oraPromemoria)
        .apply()

    // --- minuti al giorno ---
    fun diario(): Map<LocalDate, Int> {
        val o = JSONObject(prefs.getString("diario", "{}") ?: "{}")
        return o.keys().asSequence().associate { LocalDate.parse(it) to o.getInt(it) }
    }

    fun aggiungiSecondi(giorno: LocalDate, secondi: Int) {
        if (secondi <= 0) return
        val o = JSONObject(prefs.getString("diario", "{}") ?: "{}")
        o.put(giorno.toString(), o.optInt(giorno.toString()) + secondi)
        prefs.edit().putString("diario", o.toString()).apply()
    }

    // --- parole da ripassare ---
    fun parole(): List<ParolaRipasso> {
        val a = JSONArray(prefs.getString("parole", "[]") ?: "[]")
        return (0 until a.length()).map { a.getJSONObject(it) }.map {
            ParolaRipasso(
                it.getString("parola"), it.optString("significato"), it.optString("esempio"),
                it.optInt("scatola"), LocalDate.parse(it.getString("prossimo")),
            )
        }
    }

    fun salvaParole(parole: List<ParolaRipasso>) {
        val a = JSONArray()
        parole.forEach {
            a.put(
                JSONObject().put("parola", it.parola).put("significato", it.significato).put("esempio", it.esempio)
                    .put("scatola", it.scatola).put("prossimo", it.prossimo.toString()),
            )
        }
        prefs.edit().putString("parole", a.toString()).apply()
    }

    // --- storico sessioni (ultime 50) ---
    fun sessioni(): List<SessioneSalvata> {
        val a = JSONArray(prefs.getString("sessioni", "[]") ?: "[]")
        return (0 until a.length()).map { a.getJSONObject(it) }.map {
            SessioneSalvata(
                LocalDate.parse(it.getString("data")), it.getString("scenario"), it.optInt("secondi"),
                it.optInt("battute"), Revisione.daJson(it.optJSONObject("revisione") ?: JSONObject()),
            )
        }
    }

    fun aggiungiSessione(s: SessioneSalvata) {
        val elenco = (listOf(s) + sessioni()).take(50)
        val a = JSONArray()
        elenco.forEach {
            a.put(
                JSONObject().put("data", it.data.toString()).put("scenario", it.scenarioId).put("secondi", it.secondi)
                    .put("battute", it.battute).put("revisione", it.revisione.json()),
            )
        }
        prefs.edit().putString("sessioni", a.toString()).apply()
    }

    fun cancellaTutto() = prefs.edit().clear().apply()
}
