package com.example.sentinelai.navigation

import com.example.sentinelai.i18n.tr

// © Roberto Di Flumeri
sealed class Screen(val route: String, private val en: String, private val it: String) {
    /** Etichetta nella lingua scelta (calcolata ogni volta, così segue lo switch IT/EN). */
    val label: String get() = tr(en, it)

    object Splash : Screen("splash", "", "")
    object Dashboard : Screen("dashboard", "Dashboard", "Dashboard")
    object Scan : Screen("scan", "Scan", "Scansione")
    object Realtime : Screen("realtime", "Real-Time", "Tempo Reale")
    object Quarantine : Screen("quarantine", "Quarantine", "Quarantena")
    object Privacy : Screen("privacy", "Privacy", "Privacy")
    object Cloud : Screen("cloud", "Cloud", "Cloud")
    object Settings : Screen("settings", "Settings", "Impostazioni")

    companion object {
        val bottomBarScreens = listOf(Dashboard, Scan, Realtime, Quarantine, Settings)
    }
}
