// Copyright © Roberto Di Flumeri
package com.scamradar.app.data

import android.content.Context

/** Preferenze dell'app. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("scamradar", Context.MODE_PRIVATE)

    /** Controlli online dei link (età del sito, liste dei siti pericolosi, link accorciati). */
    var onlineChecks: Boolean
        get() = prefs.getBoolean("online", true)
        set(value) = prefs.edit().putBoolean("online", value).apply()
}
