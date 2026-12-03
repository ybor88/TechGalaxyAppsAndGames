// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.game

import com.techgalaxy.soccermanager.data.Mentality
import com.techgalaxy.soccermanager.data.Player
import com.techgalaxy.soccermanager.data.Role
import kotlin.math.exp
import kotlin.random.Random

enum class EventType { GOAL, SAVE, MISS, YELLOW }

data class MatchEvent(
    val minute: Int,
    val home: Boolean,
    val type: EventType,
    val player: String = "",
    val assist: String = "",
    val playerId: Int = -1,
    val assistId: Int = -1,
)

/** Una squadra in campo: forza in attacco e in difesa più i titolari (per marcatori e assist). */
data class Side(
    val clubId: Int,
    val name: String,
    val short: String,
    val primary: Long,
    val secondary: Long,
    val badge: Int,
    val attack: Double,
    val defense: Double,
    val mentality: Mentality = Mentality.BALANCED,
    val players: List<Player> = emptyList(),
)

data class MatchReport(
    val home: Side,
    val away: Side,
    val homeGoals: Int,
    val awayGoals: Int,
    val events: List<MatchEvent>,
    val possessionHome: Int,
    val shotsHome: Int,
    val shotsAway: Int,
    val onTargetHome: Int,
    val onTargetAway: Int,
    val xgHome: Double,
    val xgAway: Double,
    /** Rigori se serve un vincitore e finisce in parità (coppa, eventi). */
    val pensHome: Int = -1,
    val pensAway: Int = -1,
) {
    val homeWins get() = homeGoals > awayGoals || (homeGoals == awayGoals && pensHome > pensAway)
    val awayWins get() = awayGoals > homeGoals || (homeGoals == awayGoals && pensAway > pensHome)
}

object MatchEngine {
    /** Gol attesi: dipendono da attacco contro difesa, fattore campo e mentalità. */
    fun expectedGoals(att: Double, def: Double, homeBonus: Double, own: Mentality, opp: Mentality): Double {
        var xg = 1.3 * exp((att - def) / 16.0) + homeBonus
        xg *= when (own) { Mentality.ATTACKING -> 1.18; Mentality.DEFENSIVE -> 0.82; Mentality.BALANCED -> 1.0 }
        xg *= when (opp) { Mentality.ATTACKING -> 1.12; Mentality.DEFENSIVE -> 0.85; Mentality.BALANCED -> 1.0 }
        return xg.coerceIn(0.15, 4.2)
    }

    fun play(home: Side, away: Side, rnd: Random, needWinner: Boolean = false, neutral: Boolean = false): MatchReport {
        val xgH = expectedGoals(home.attack, away.defense, if (neutral) 0.0 else 0.18, home.mentality, away.mentality)
        val xgA = expectedGoals(away.attack, home.defense, if (neutral) 0.0 else -0.08, away.mentality, home.mentality)
        val shotsExpH = 7.0 + 4.0 * xgH
        val shotsExpA = 7.0 + 4.0 * xgA
        val events = mutableListOf<MatchEvent>()
        var gh = 0; var ga = 0; var sh = 0; var sa = 0; var th = 0; var ta = 0
        val booked = mutableSetOf<Int>()
        for (minute in 1..90) {
            for (isHome in listOf(true, false)) {
                val side = if (isHome) home else away
                val shotsExp = if (isHome) shotsExpH else shotsExpA
                val xg = if (isHome) xgH else xgA
                if (rnd.nextDouble() < shotsExp / 90.0) {
                    if (isHome) sh++ else sa++
                    val r = rnd.nextDouble()
                    val (shooter, assist) = pickScorer(side.players, rnd)
                    when {
                        r < xg / shotsExp -> {
                            if (isHome) { gh++; th++ } else { ga++; ta++ }
                            events += MatchEvent(minute, isHome, EventType.GOAL, shooter?.name ?: side.name, assist?.name ?: "",
                                shooter?.id ?: -1, assist?.id ?: -1)
                        }
                        r < 0.42 -> {
                            if (isHome) th++ else ta++
                            events += MatchEvent(minute, isHome, EventType.SAVE, shooter?.name ?: side.name)
                        }
                        else -> events += MatchEvent(minute, isHome, EventType.MISS, shooter?.name ?: side.name)
                    }
                }
                if (rnd.nextDouble() < 0.022) {
                    val p = side.players.filter { it.role != Role.GK && it.id !in booked }.randomOrNull(rnd)
                    if (p != null) {
                        booked += p.id
                        events += MatchEvent(minute, isHome, EventType.YELLOW, p.name, playerId = p.id)
                    }
                }
            }
        }
        val diff = (home.attack + home.defense) - (away.attack + away.defense)
        val mentalityShift = { m: Mentality -> when (m) { Mentality.ATTACKING -> 4; Mentality.DEFENSIVE -> -4; else -> 0 } }
        val poss = (50 + diff * 0.9 + mentalityShift(home.mentality) - mentalityShift(away.mentality) + rnd.nextInt(-3, 4))
            .toInt().coerceIn(28, 72)
        var ph = -1; var pa = -1
        if (needWinner && gh == ga) {
            ph = 0; pa = 0
            repeat(5) { if (rnd.nextDouble() < 0.76) ph++; if (rnd.nextDouble() < 0.76) pa++ }
            while (ph == pa) { if (rnd.nextDouble() < 0.76) ph++; if (rnd.nextDouble() < 0.76) pa++ }
        }
        return MatchReport(home, away, gh, ga, events, poss, sh, sa, th, ta, xgH, xgA, ph, pa)
    }

    /** Chi tira: gli attaccanti più spesso, poi i centrocampisti; l'assist da un compagno. */
    private fun pickScorer(players: List<Player>, rnd: Random): Pair<Player?, Player?> {
        val field = players.filter { it.role != Role.GK }
        if (field.isEmpty()) return null to null
        fun weight(p: Player) = when (p.role) { Role.FW -> 6.0; Role.MF -> 3.0; Role.DF -> 1.0; Role.GK -> 0.02 } * p.rating
        val shooter = weighted(field, rnd, ::weight)
        val assist = if (rnd.nextDouble() < 0.75) weighted(field.filter { it.id != shooter.id }.ifEmpty { field }, rnd) {
            when (it.role) { Role.MF -> 5.0; Role.FW -> 3.0; else -> 1.5 } * it.rating
        } else null
        return shooter to assist
    }

    private fun <T> weighted(list: List<T>, rnd: Random, w: (T) -> Double): T {
        val total = list.sumOf(w)
        var r = rnd.nextDouble() * total
        for (x in list) { r -= w(x); if (r <= 0) return x }
        return list.last()
    }
}
