// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.data

import com.techgalaxy.soccermanager.i18n.tr
import kotlinx.serialization.Serializable

@Serializable
enum class Role(
    private val labelEn: String, private val labelIt: String,
    private val pluralEn: String, private val pluralIt: String,
    private val shortEn: String, private val shortIt: String,
) {
    GK("Goalkeeper", "Portiere", "Goalkeepers", "Portieri", "GK", "POR"),
    DF("Defender", "Difensore", "Defenders", "Difensori", "DEF", "DIF"),
    MF("Midfielder", "Centrocampista", "Midfielders", "Centrocampisti", "MID", "CEN"),
    FW("Forward", "Attaccante", "Forwards", "Attaccanti", "FWD", "ATT");

    val label: String get() = tr(labelEn, labelIt)
    val plural: String get() = tr(pluralEn, pluralIt)
    val short: String get() = tr(shortEn, shortIt)
}

@Serializable
data class Player(
    val id: Int,
    val name: String,
    val role: Role,
    var rating: Int,
    var potential: Int,
    var age: Int,
    var number: Int,
    var clubId: Int,
    /** Condizione fisica 0..100: cala giocando, risale a riposo. */
    var fitness: Int = 100,
    var goals: Int = 0,
    var assists: Int = 0,
    var apps: Int = 0,
    var trainedTimes: Int = 0,
)

@Serializable
data class Club(
    val id: Int,
    var name: String,
    var short: String,
    var primary: Long,
    var secondary: Long,
    /** Disegno dello stemma (0..5). */
    var badge: Int,
    val user: Boolean = false,
)

@Serializable
enum class Mentality(private val labelEn: String, private val labelIt: String) {
    DEFENSIVE("Defensive", "Difensiva"), BALANCED("Balanced", "Equilibrata"), ATTACKING("Attacking", "Offensiva");

    val label: String get() = tr(labelEn, labelIt)
}

/** Posizione in campo di un modulo: ruolo e coordinate (x 0..1 da sinistra, y 0..1 dalla porta avversaria). */
@Serializable
data class Slot(val role: Role, val x: Float, val y: Float)

@Serializable
enum class Formation(val label: String, val slots: List<Slot>) {
    F433("4-3-3", listOf(
        Slot(Role.GK, .5f, .92f),
        Slot(Role.DF, .12f, .72f), Slot(Role.DF, .37f, .76f), Slot(Role.DF, .63f, .76f), Slot(Role.DF, .88f, .72f),
        Slot(Role.MF, .25f, .5f), Slot(Role.MF, .5f, .54f), Slot(Role.MF, .75f, .5f),
        Slot(Role.FW, .18f, .24f), Slot(Role.FW, .5f, .18f), Slot(Role.FW, .82f, .24f),
    )),
    F442("4-4-2", listOf(
        Slot(Role.GK, .5f, .92f),
        Slot(Role.DF, .12f, .72f), Slot(Role.DF, .37f, .76f), Slot(Role.DF, .63f, .76f), Slot(Role.DF, .88f, .72f),
        Slot(Role.MF, .12f, .48f), Slot(Role.MF, .37f, .52f), Slot(Role.MF, .63f, .52f), Slot(Role.MF, .88f, .48f),
        Slot(Role.FW, .35f, .2f), Slot(Role.FW, .65f, .2f),
    )),
    F352("3-5-2", listOf(
        Slot(Role.GK, .5f, .92f),
        Slot(Role.DF, .22f, .75f), Slot(Role.DF, .5f, .78f), Slot(Role.DF, .78f, .75f),
        Slot(Role.MF, .08f, .48f), Slot(Role.MF, .3f, .55f), Slot(Role.MF, .5f, .45f), Slot(Role.MF, .7f, .55f), Slot(Role.MF, .92f, .48f),
        Slot(Role.FW, .35f, .2f), Slot(Role.FW, .65f, .2f),
    )),
    F4231("4-2-3-1", listOf(
        Slot(Role.GK, .5f, .92f),
        Slot(Role.DF, .12f, .72f), Slot(Role.DF, .37f, .76f), Slot(Role.DF, .63f, .76f), Slot(Role.DF, .88f, .72f),
        Slot(Role.MF, .35f, .58f), Slot(Role.MF, .65f, .58f),
        Slot(Role.MF, .15f, .36f), Slot(Role.MF, .5f, .38f), Slot(Role.MF, .85f, .36f),
        Slot(Role.FW, .5f, .16f),
    )),
}

@Serializable
data class Fixture(
    val round: Int,
    val home: Int,
    val away: Int,
    var homeGoals: Int = -1,
    var awayGoals: Int = -1,
) {
    val played get() = homeGoals >= 0
}

/** Turno di coppa: 0 ottavi, 1 quarti, 2 semifinali, 3 finale. */
@Serializable
data class CupTie(
    val stage: Int,
    val home: Int,
    val away: Int,
    var homeGoals: Int = -1,
    var awayGoals: Int = -1,
    var winner: Int = -1,
    var penalties: Boolean = false,
)

@Serializable
enum class MissionType { WIN, GOALS, TRAIN, BUY, RIVALS, PLAY }

@Serializable
data class Mission(val type: MissionType, val text: String, val target: Int, val coins: Long, val gems: Int, var progress: Int = 0, var claimed: Boolean = false) {
    val done get() = progress >= target

    /** Testo mostrato nella lingua scelta (quello salvato resta nella lingua del giorno in cui è nata la missione). */
    val label: String get() = when (type) {
        MissionType.WIN -> tr("Win $target match" + (if (target > 1) "es" else ""), "Vinci $target partit" + (if (target > 1) "e" else "a"))
        MissionType.GOALS -> tr("Score $target goals", "Segna $target gol")
        MissionType.TRAIN -> tr("Train $target players", "Allena $target giocatori")
        MissionType.BUY -> tr("Sign $target player" + (if (target > 1) "s" else ""), "Acquista $target giocator" + (if (target > 1) "i" else "e"))
        MissionType.RIVALS -> tr("Play $target Rivals challenges", "Gioca $target sfide Rivals")
        MissionType.PLAY -> tr("Play $target matches", "Gioca $target partite")
    }
}

@Serializable
data class Rival(val id: Int, val manager: String, val club: String, val short: String, val primary: Long, val secondary: Long, val badge: Int, val strength: Int, val trophies: Int)

@Serializable
data class NewsItem(val text: String, val day: String)

/** Tutta la carriera: salvata in un file sul telefono dopo ogni azione. */
@Serializable
data class Career(
    var season: Int = 1,
    var userClubId: Int = 0,
    val clubs: MutableList<Club> = mutableListOf(),
    val players: MutableList<Player> = mutableListOf(),
    var fixtures: MutableList<Fixture> = mutableListOf(),
    var cup: MutableList<CupTie> = mutableListOf(),
    /** Prossima giornata di campionato da giocare (1..). */
    var round: Int = 1,
    var coins: Long = 1_250_000,
    var gems: Int = 850,
    var xp: Int = 0,
    var formation: Formation = Formation.F433,
    var mentality: Mentality = Mentality.BALANCED,
    /** Id dei giocatori titolari, nell'ordine degli slot del modulo. */
    var lineup: MutableList<Int> = mutableListOf(),
    var nextPlayerId: Int = 1,
    var market: MutableList<Int> = mutableListOf(),
    var day: String = "",
    var trainingLeft: Int = 3,
    var rivalsLeft: Int = 5,
    var rivalsPoints: Int = 1000,
    var rivals: MutableList<Rival> = mutableListOf(),
    var missions: MutableList<Mission> = mutableListOf(),
    var eventWeek: String = "",
    var eventStage: Int = 0,
    var news: MutableList<NewsItem> = mutableListOf(),
    var seasonOver: Boolean = false,
    var trophies: MutableList<String> = mutableListOf(),
    var wins: Int = 0,
    var draws: Int = 0,
    var losses: Int = 0,
    /** Club del campionato (gli altri giocano solo la coppa). */
    var leagueIds: MutableList<Int> = mutableListOf(),
    var goalsFor: Int = 0,
    var goalsAgainst: Int = 0,
    var shotsFor: Int = 0,
    var shotsAgainst: Int = 0,
    var possessionSum: Int = 0,
    var matches: Int = 0,
    var cleanSheets: Int = 0,
    var gemBonusDay: String = "",
    var rivalsWins: Int = 0,
) {
    fun club(id: Int) = clubs.first { it.id == id }
    fun player(id: Int) = players.firstOrNull { it.id == id }
    fun squad(clubId: Int = userClubId) = players.filter { it.clubId == clubId }
    val userClub get() = club(userClubId)
    val level get() = 1 + xp / 500
    val levelProgress get() = (xp % 500) / 500f
    val totalRounds get() = (leagueIds.size - 1) * 2
}
