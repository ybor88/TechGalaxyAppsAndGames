// LifeHub AI — applicazione: crea i canali di notifica e pianifica i promemoria. © Roberto Di Flumeri
package com.lifehub.ai

import android.app.Application
import com.lifehub.ai.dati.Pianificatore

class LifeHubApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.lifehub.ai.i18n.L10n.init(this)
        Pianificatore.creaCanali(this)
        Pianificatore.pianifica(this)
    }
}
