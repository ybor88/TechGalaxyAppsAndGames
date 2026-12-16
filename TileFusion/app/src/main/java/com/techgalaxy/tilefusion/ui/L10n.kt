// Copyright © Roberto Di Flumeri
package com.techgalaxy.tilefusion.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Lingua dell'interfaccia (italiano / inglese), come nell'app AIForge: ogni testo è scritto nelle due
 * lingue dove serve, tr("English", "Italiano"). Di base segue la lingua del telefono (italiano → it,
 * altre → en); la scelta fatta dal menu resta salvata sul telefono.
 */
object L10n {
    private const val PREFS = "tile_fusion"
    private const val KEY = "lang"

    var lang by mutableStateOf(if (Locale.getDefault().language == "it") "it" else "en")
        private set
    val isIt: Boolean get() = lang == "it"

    fun init(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?.takeIf { it == "it" || it == "en" }?.let { lang = it }
    }

    fun set(context: Context, value: String) {
        lang = if (value == "it") "it" else "en"
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, lang).apply()
    }
}

fun tr(en: String, it: String): String = if (L10n.isIt) it else en
