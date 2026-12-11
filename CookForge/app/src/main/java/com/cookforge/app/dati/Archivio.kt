// CookForge — dati salvati sul telefono: sessione AIForge, id anonimo del telefono, ultimi ingredienti. © Roberto Di Flumeri
package com.cookforge.app.dati

import android.content.Context
import java.util.UUID

class Archivio(context: Context) {
    private val prefs = context.getSharedPreferences("cookforge", Context.MODE_PRIVATE)

    fun token(): String? = prefs.getString("token", null)

    fun utente(): Utente? {
        val id = prefs.getInt("utente_id", 0)
        if (id == 0 || token() == null) return null
        return Utente(id, prefs.getString("utente_nome", "").orEmpty(), prefs.getString("utente_email", "").orEmpty(), prefs.getString("utente_avatar", null))
    }

    fun salvaSessione(token: String, u: Utente) {
        prefs.edit().putString("token", token).putInt("utente_id", u.id).putString("utente_nome", u.nome)
            .putString("utente_email", u.email).putString("utente_avatar", u.avatar).apply()
    }

    fun esci() {
        prefs.edit().remove("token").remove("utente_id").remove("utente_nome").remove("utente_email").remove("utente_avatar").apply()
    }

    /** Identificativo anonimo del telefono, usato dal server solo per i limiti giornalieri dell'IA gratuita. */
    fun idDispositivo(): String = prefs.getString("dispositivo", null) ?: UUID.randomUUID().toString().also {
        prefs.edit().putString("dispositivo", it).apply()
    }

    fun ingredienti(): List<String> = prefs.getString("ingredienti", "").orEmpty().split('|').filter { it.isNotBlank() }

    fun salvaIngredienti(lista: List<String>) {
        prefs.edit().putString("ingredienti", lista.joinToString("|")).apply()
    }
}
