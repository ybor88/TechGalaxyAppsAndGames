// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.game

import com.techgalaxy.soccermanager.i18n.tr
import com.techgalaxy.soccermanager.data.Career
import com.techgalaxy.soccermanager.data.Club
import com.techgalaxy.soccermanager.data.CupTie
import com.techgalaxy.soccermanager.data.Fixture
import com.techgalaxy.soccermanager.data.Formation
import com.techgalaxy.soccermanager.data.Mentality
import com.techgalaxy.soccermanager.data.Mission
import com.techgalaxy.soccermanager.data.MissionType
import com.techgalaxy.soccermanager.data.NewsItem
import com.techgalaxy.soccermanager.data.Player
import com.techgalaxy.soccermanager.data.Rival
import com.techgalaxy.soccermanager.data.Role
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random

val CUP_STAGES: List<String> get() = listOf(tr("Round of 16", "Ottavi"), tr("Quarter-final", "Quarti"), tr("Semi-final", "Semifinale"), tr("Final", "Finale"))
/** Dopo quale giornata di campionato si gioca ogni turno di coppa. */
val CUP_AFTER_ROUND = listOf(3, 7, 11, 15)
const val SQUAD_MIN = 16
const val SQUAD_MAX = 26
const val TRAININGS_PER_DAY = 3
const val RIVALS_PER_DAY = 5
val EVENT_STRENGTH = listOf(72.0, 77.0, 82.0)
val EVENT_GEMS = listOf(30, 50, 100)

data class StandingRow(val clubId: Int, var p: Int = 0, var w: Int = 0, var d: Int = 0, var l: Int = 0, var gf: Int = 0, var ga: Int = 0) {
    val pts get() = w * 3 + d
    val gd get() = gf - ga
}

sealed class NextMatch {
    data class League(val fixture: Fixture) : NextMatch()
    data class Cup(val tie: CupTie) : NextMatch()
}

/** Esito di una partita dell'utente, con i premi già assegnati. */
data class Outcome(
    val report: MatchReport,
    val userHome: Boolean,
    val competition: String,
    val coins: Long,
    val gems: Int,
    val xp: Int,
    val note: String = "",
) {
    val userGoals get() = if (userHome) report.homeGoals else report.awayGoals
    val oppGoals get() = if (userHome) report.awayGoals else report.homeGoals
    val won get() = if (userHome) report.homeWins else report.awayWins
    val lost get() = if (userHome) report.awayWins else report.homeWins
}

object Game {

    // ---------- Creazione ----------

    fun newCareer(name: String, short: String, primary: Long, secondary: Long, badge: Int, rnd: Random = Random.Default): Career {
        val c = Career()
        c.clubs += Club(0, name, short, primary, secondary, badge, user = true)
        val ai = Names.clubs.shuffled(rnd).take(15)
        ai.forEachIndexed { i, (n, s, colors) -> c.clubs += Club(i + 1, n, s, colors.first, colors.second, rnd.nextInt(6)) }
        c.leagueIds = (0..9).toMutableList()
        // Livelli: lega tra 64 e 77, le altre di coppa più deboli.
        val leagueBases = (0 until 9).map { 64 + it * 13 / 8 }.shuffled(rnd)
        makeSquad(c, 0, 69, rnd)
        for (i in 1..9) makeSquad(c, i, leagueBases[i - 1], rnd)
        for (i in 10..15) makeSquad(c, i, 60 + rnd.nextInt(11), rnd)
        c.rivals = Names.managers.shuffled(rnd).take(10).mapIndexed { i, m ->
            val (cn, cs, col) = Names.clubs[(i * 5 + 3) % Names.clubs.size]
            Rival(i, m, "$cn Online", cs, col.first, col.second, rnd.nextInt(6), 66 + i * 2 + rnd.nextInt(3), rnd.nextInt(8))
        }.toMutableList()
        startSeason(c, rnd)
        autoLineup(c)
        news(c, tr("Welcome, coach! ${c.userClub.name} is ready for season 1.", "Benvenuto mister! ${c.userClub.name} è pronta per la stagione 1."))
        return c
    }

    private val shirtNumbers = mapOf(
        Role.GK to listOf(1, 12, 22), Role.DF to listOf(2, 3, 4, 5, 13, 15, 23, 24, 26),
        Role.MF to listOf(6, 8, 10, 14, 16, 18, 20, 21, 25), Role.FW to listOf(7, 9, 11, 17, 19, 27, 29),
    )

    private fun makeSquad(c: Career, clubId: Int, base: Int, rnd: Random) {
        val plan = listOf(Role.GK to 2, Role.DF to 6, Role.MF to 6, Role.FW to 4)
        for ((role, n) in plan) repeat(n) { i ->
            val bonus = if (i < (if (role == Role.GK) 1 else n - 2)) 2 else -4
            c.players += newPlayer(c, role, base + bonus + rnd.nextInt(-4, 5), rnd, clubId)
        }
    }

    fun newPlayer(c: Career, role: Role, rating: Int, rnd: Random, clubId: Int): Player {
        val age = 18 + rnd.nextInt(17)
        val r = rating.coerceIn(45, 92)
        val pot = (r + when { age <= 21 -> rnd.nextInt(6, 17); age <= 24 -> rnd.nextInt(2, 9); else -> rnd.nextInt(0, 3) }).coerceAtMost(95)
        val name = "${Names.first.random(rnd)} ${Names.last.random(rnd)}"
        val p = Player(c.nextPlayerId++, name, role, r, pot, age, freeNumber(c, clubId, role), clubId)
        return p
    }

    private fun freeNumber(c: Career, clubId: Int, role: Role): Int {
        if (clubId < 0) return 0
        val used = c.players.filter { it.clubId == clubId }.map { it.number }.toSet()
        return shirtNumbers.getValue(role).firstOrNull { it !in used } ?: (30..99).first { it !in used }
    }

    private fun startSeason(c: Career, rnd: Random) {
        c.fixtures = roundRobin(c.leagueIds.shuffled(rnd)).toMutableList()
        c.round = 1
        val draw = c.clubs.map { it.id }.shuffled(rnd)
        c.cup = (0 until 8).map { CupTie(0, draw[it * 2], draw[it * 2 + 1]) }.toMutableList()
        c.seasonOver = false
        c.wins = 0; c.draws = 0; c.losses = 0
        c.goalsFor = 0; c.goalsAgainst = 0; c.shotsFor = 0; c.shotsAgainst = 0
        c.possessionSum = 0; c.matches = 0; c.cleanSheets = 0
        c.players.forEach { it.goals = 0; it.assists = 0; it.apps = 0; it.fitness = 100 }
        refreshMarket(c, rnd)
    }

    /** Girone all'italiana con andata e ritorno (metodo del cerchio). */
    fun roundRobin(ids: List<Int>): List<Fixture> {
        val n = ids.size
        val list = ids.toMutableList()
        val first = mutableListOf<Fixture>()
        for (r in 0 until n - 1) {
            for (i in 0 until n / 2) {
                val a = list[i]; val b = list[n - 1 - i]
                first += if ((r + i) % 2 == 0) Fixture(r + 1, a, b) else Fixture(r + 1, b, a)
            }
            list.add(1, list.removeAt(n - 1))
        }
        return first + first.map { Fixture(it.round + n - 1, it.away, it.home) }
    }

    // ---------- Valore e forza ----------

    fun value(p: Player): Long {
        val base = (p.rating - 45).coerceAtLeast(1).toDouble().pow(2.25) * 480
        val ageF = when { p.age <= 21 -> 1.45; p.age <= 25 -> 1.2; p.age <= 29 -> 1.0; p.age <= 32 -> 0.7; else -> 0.45 }
        val potF = 1 + (p.potential - p.rating).coerceAtLeast(0) * 0.025
        return ((base * ageF * potF) / 5000).roundToLong() * 5000
    }

    fun effective(p: Player, role: Role): Double {
        val fit = 0.8 + 0.2 * p.fitness / 100.0
        val pos = if (p.role == role) 1.0 else if (p.role == Role.GK || role == Role.GK) 0.55 else 0.86
        return p.rating * fit * pos
    }

    /** Miglior formazione possibile per un club con il modulo dato. */
    fun bestLineup(squad: List<Player>, formation: Formation): List<Int> {
        val used = mutableSetOf<Int>()
        // Prima i ruoli con meno alternative, così non si "rubano" giocatori.
        val order = formation.slots.indices.sortedBy { formation.slots[it].role.ordinal.let { r -> if (r == 0) 0 else 1 } }
        val result = IntArray(formation.slots.size) { -1 }
        for (i in order) {
            val role = formation.slots[i].role
            val pick = squad.filter { it.id !in used }.maxByOrNull { effective(it, role) } ?: continue
            used += pick.id; result[i] = pick.id
        }
        return result.toList()
    }

    fun autoLineup(c: Career) {
        c.lineup = bestLineup(c.squad(), c.formation).toMutableList()
    }

    /** Ripara la formazione se qualcuno è stato venduto o manca. */
    fun validLineup(c: Career): List<Int> {
        val squadIds = c.squad().map { it.id }.toSet()
        if (c.lineup.size != c.formation.slots.size || c.lineup.any { it !in squadIds } || c.lineup.toSet().size != c.lineup.size) autoLineup(c)
        return c.lineup
    }

    fun strength(c: Career, clubId: Int): Pair<Double, Double> {
        val (formation, ids) = if (clubId == c.userClubId) c.formation to validLineup(c)
        else Formation.F433 to bestLineup(c.squad(clubId), Formation.F433)
        var att = 0.0; var attW = 0.0; var def = 0.0; var defW = 0.0
        formation.slots.forEachIndexed { i, slot ->
            val p = c.player(ids.getOrElse(i) { -1 }) ?: return@forEachIndexed
            val e = effective(p, slot.role)
            val (aw, dw) = when (slot.role) { Role.FW -> 3.0 to 0.3; Role.MF -> 2.0 to 1.5; Role.DF -> 0.5 to 3.0; Role.GK -> 0.0 to 3.0 }
            att += e * aw; attW += aw; def += e * dw; defW += dw
        }
        // Moduli incompleti (pochi giocatori) pesano come buchi in campo.
        val missing = ids.count { it < 0 }
        val penalty = missing * 4.0
        return (att / attW.coerceAtLeast(1.0) - penalty) to (def / defW.coerceAtLeast(1.0) - penalty)
    }

    fun overall(c: Career, clubId: Int): Int = strength(c, clubId).let { ((it.first + it.second) / 2).roundToInt() }

    fun side(c: Career, clubId: Int): Side {
        val club = c.club(clubId)
        val (a, d) = strength(c, clubId)
        val ids = if (clubId == c.userClubId) validLineup(c) else bestLineup(c.squad(clubId), Formation.F433)
        return Side(clubId, club.name, club.short, club.primary, club.secondary, club.badge, a, d,
            if (clubId == c.userClubId) c.mentality else Mentality.BALANCED, ids.mapNotNull { c.player(it) })
    }

    // ---------- Calendario ----------

    fun cupStage(c: Career): Int = c.cup.maxOfOrNull { it.stage } ?: 0

    fun userInCup(c: Career): Boolean {
        val stage = cupStage(c)
        return c.cup.any { it.stage == stage && (it.home == c.userClubId || it.away == c.userClubId) && (it.winner < 0 || it.winner == c.userClubId) }
    }

    fun cupWinner(c: Career): Int = c.cup.firstOrNull { it.stage == 3 && it.winner >= 0 }?.winner ?: -1

    fun cupLabel(c: Career): String {
        val w = cupWinner(c)
        return when {
            w == c.userClubId -> tr("Won! 🏆", "Vinta! 🏆")
            w >= 0 || !userInCup(c) -> tr("Knocked out", "Eliminato")
            else -> CUP_STAGES[cupStage(c)]
        }
    }

    private fun cupDue(c: Career): Boolean {
        val stage = cupStage(c)
        val pending = c.cup.any { it.stage == stage && it.winner < 0 }
        return pending && c.round - 1 >= CUP_AFTER_ROUND[stage]
    }

    /** Gioca in silenzio i turni di coppa in cui l'utente non c'è più. */
    private fun simulateSilentCup(c: Career, rnd: Random) {
        while (cupDue(c) && !userInCup(c)) playCupStage(c, rnd, null)
    }

    fun nextMatch(c: Career, rnd: Random = Random.Default): NextMatch? {
        simulateSilentCup(c, rnd)
        if (cupDue(c)) {
            val stage = cupStage(c)
            return NextMatch.Cup(c.cup.first { it.stage == stage && (it.home == c.userClubId || it.away == c.userClubId) })
        }
        if (c.round > c.totalRounds) return null
        return NextMatch.League(c.fixtures.first { it.round == c.round && (it.home == c.userClubId || it.away == c.userClubId) })
    }

    fun opponentOf(c: Career, next: NextMatch): Int = when (next) {
        is NextMatch.League -> if (next.fixture.home == c.userClubId) next.fixture.away else next.fixture.home
        is NextMatch.Cup -> if (next.tie.home == c.userClubId) next.tie.away else next.tie.home
    }

    fun playNext(c: Career, rnd: Random = Random.Default): Outcome? {
        val next = nextMatch(c, rnd) ?: return null
        val out = when (next) {
            is NextMatch.League -> playLeagueRound(c, rnd)
            is NextMatch.Cup -> playCupStage(c, rnd, c.userClubId)!!
        }
        simulateSilentCup(c, rnd)
        if (c.round > c.totalRounds && cupWinner(c) >= 0 && !c.seasonOver) endSeason(c)
        return out
    }

    private fun applyReport(c: Career, r: MatchReport) {
        for (side in listOf(r.home, r.away)) side.players.forEach { p ->
            p.apps++
            p.fitness = (p.fitness - 14 - (if (side.mentality == Mentality.ATTACKING) 3 else 0)).coerceAtLeast(35)
        }
        r.events.filter { it.type == EventType.GOAL }.forEach { e ->
            c.player(e.playerId)?.let { it.goals++ }
            c.player(e.assistId)?.let { it.assists++ }
        }
    }

    private fun recordUser(c: Career, r: MatchReport, userHome: Boolean) {
        val gf = if (userHome) r.homeGoals else r.awayGoals
        val ga = if (userHome) r.awayGoals else r.homeGoals
        c.goalsFor += gf; c.goalsAgainst += ga
        c.shotsFor += if (userHome) r.shotsHome else r.shotsAway
        c.shotsAgainst += if (userHome) r.shotsAway else r.shotsHome
        c.possessionSum += if (userHome) r.possessionHome else 100 - r.possessionHome
        c.matches++
        if (ga == 0) c.cleanSheets++
        val won = if (userHome) r.homeWins else r.awayWins
        val lost = if (userHome) r.awayWins else r.homeWins
        when { won -> c.wins++; lost -> c.losses++; else -> c.draws++ }
        progress(c, MissionType.PLAY, 1)
        if (won) progress(c, MissionType.WIN, 1)
        progress(c, MissionType.GOALS, gf)
    }

    private fun playLeagueRound(c: Career, rnd: Random): Outcome {
        var out: Outcome? = null
        for (f in c.fixtures.filter { it.round == c.round }) {
            val r = MatchEngine.play(side(c, f.home), side(c, f.away), rnd)
            f.homeGoals = r.homeGoals; f.awayGoals = r.awayGoals
            applyReport(c, r)
            if (f.home == c.userClubId || f.away == c.userClubId) {
                val home = f.home == c.userClubId
                recordUser(c, r, home)
                val o0 = Outcome(r, home, tr("League · Matchday ${c.round}", "Campionato · Giornata ${c.round}"), 0, 0, 0)
                val (coins, xp) = when { o0.won -> 60_000L to 80; o0.lost -> 10_000L to 20; else -> 25_000L to 40 }
                c.coins += coins
                addXp(c, xp)
                out = o0.copy(coins = coins, xp = xp)
            }
        }
        // Riposo: chi non ha giocato recupera di più.
        val played = c.fixtures.filter { it.round == c.round }.flatMap { listOf(it.home, it.away) }.toSet()
        c.players.forEach { it.fitness = (it.fitness + if (it.clubId in played) 12 else 25).coerceAtMost(100) }
        c.round++
        refreshMarket(c, rnd)
        val o = out!!
        news(c, "${o.report.home.name} ${o.report.homeGoals}-${o.report.awayGoals} ${o.report.away.name} (${o.competition})")
        return o
    }

    private fun playCupStage(c: Career, rnd: Random, userId: Int?): Outcome? {
        val stage = cupStage(c)
        var out: Outcome? = null
        val ties = c.cup.filter { it.stage == stage && it.winner < 0 }
        for (t in ties) {
            val r = MatchEngine.play(side(c, t.home), side(c, t.away), rnd, needWinner = true)
            t.homeGoals = r.homeGoals; t.awayGoals = r.awayGoals
            t.penalties = r.pensHome >= 0
            t.winner = if (r.homeWins) t.home else t.away
            applyReport(c, r)
            if (userId != null && (t.home == userId || t.away == userId)) {
                val home = t.home == userId
                recordUser(c, r, home)
                val o0 = Outcome(r, home, tr("Cup · ${CUP_STAGES[stage]}", "Coppa · ${CUP_STAGES[stage]}"), 0, 0, 0)
                var coins = if (o0.won) 100_000L else 15_000L
                var gems = if (o0.won) 15 else 0
                var note = if (o0.won) (if (stage < 3) tr("Through to the next round: ${CUP_STAGES[stage + 1]}!", "Passi il turno: ${CUP_STAGES[stage + 1]}!") else "") else tr("Knocked out of the cup.", "Eliminato dalla coppa.")
                if (o0.won && stage == 3) {
                    coins += 500_000; gems += 100
                    c.trophies += tr("Cup · Season ${c.season}", "Coppa · Stagione ${c.season}")
                    note = tr("You won the Cup! +500,000 coins and +100 gems", "Hai vinto la Coppa! +500.000 monete e +100 gemme")
                }
                c.coins += coins; c.gems += gems
                val xp = if (o0.won) 100 else 30
                addXp(c, xp)
                out = o0.copy(coins = coins, gems = gems, xp = xp, note = note)
                news(c, tr("Cup ${CUP_STAGES[stage]}: ${r.home.name} ${r.homeGoals}-${r.awayGoals} ${r.away.name}", "Coppa ${CUP_STAGES[stage]}: ${r.home.name} ${r.homeGoals}-${r.awayGoals} ${r.away.name}") +
                    if (t.penalties) tr(" (pens ${r.pensHome}-${r.pensAway})", " (rig. ${r.pensHome}-${r.pensAway})") else "")
            }
        }
        if (stage < 3) {
            val winners = ties.map { it.winner }
            c.cup.addAll(winners.chunked(2).map { CupTie(stage + 1, it[0], it[1]) })
        } else if (userId == null) {
            news(c, tr("The Cup goes to ${c.club(cupWinner(c)).name}.", "La Coppa va a ${c.club(cupWinner(c)).name}."))
        }
        return out
    }

    fun standings(c: Career): List<StandingRow> {
        val rows = c.leagueIds.associateWith { StandingRow(it) }
        for (f in c.fixtures.filter { it.played }) {
            val h = rows.getValue(f.home); val a = rows.getValue(f.away)
            h.p++; a.p++; h.gf += f.homeGoals; h.ga += f.awayGoals; a.gf += f.awayGoals; a.ga += f.homeGoals
            when { f.homeGoals > f.awayGoals -> { h.w++; a.l++ }; f.homeGoals < f.awayGoals -> { a.w++; h.l++ }; else -> { h.d++; a.d++ } }
        }
        return rows.values.sortedWith(compareByDescending<StandingRow> { it.pts }.thenByDescending { it.gd }.thenByDescending { it.gf }
            .thenBy { if (it.clubId == c.userClubId) 0 else 1 })
    }

    fun position(c: Career): Int = standings(c).indexOfFirst { it.clubId == c.userClubId } + 1

    fun topScorers(c: Career, n: Int = 15): List<Player> =
        c.players.filter { it.clubId >= 0 && (it.goals > 0 || it.assists > 0) }
            .sortedWith(compareByDescending<Player> { it.goals }.thenByDescending { it.assists }).take(n)

    // ---------- Fine stagione ----------

    private fun endSeason(c: Career) {
        c.seasonOver = true
        val pos = position(c)
        val prize = (11 - pos) * 80_000L
        c.coins += prize
        if (pos == 1) {
            c.coins += 1_000_000; c.gems += 200
            c.trophies += tr("League · Season ${c.season}", "Campionato · Stagione ${c.season}")
            news(c, tr("CHAMPIONS! ${c.userClub.name} win the league: +1,000,000 coins and +200 gems.", "CAMPIONI! ${c.userClub.name} vince il campionato: +1.000.000 monete e +200 gemme."))
        } else news(c, tr("Season ${c.season} finished in position $pos. Prize: ${formatCoins(prize)} coins.", "Stagione ${c.season} chiusa al $pos° posto. Premio: ${formatCoins(prize)} monete."))
        addXp(c, (11 - pos) * 40)
    }

    /** Nuova stagione: età +1, i giovani crescono, i veterani calano, nuovo calendario. */
    fun newSeason(c: Career, rnd: Random = Random.Default) {
        c.season++
        c.players.removeAll { it.clubId < 0 }
        for (p in c.players) {
            p.age++
            p.rating = when {
                p.age <= 23 -> (p.rating + rnd.nextInt(1, 5)).coerceAtMost(p.potential)
                p.age <= 28 -> (p.rating + rnd.nextInt(0, 3)).coerceAtMost(p.potential)
                p.age <= 31 -> p.rating + rnd.nextInt(-1, 2)
                else -> p.rating - rnd.nextInt(1, 4)
            }.coerceIn(40, 95)
            p.trainedTimes = 0
        }
        // Le squadre IA sostituiscono i veterani a fine carriera con giovani.
        val retiring = c.players.filter { it.age >= 36 && it.clubId != c.userClubId }
        for (old in retiring) {
            c.players.remove(old)
            c.players += newPlayer(c, old.role, old.rating - 6 + rnd.nextInt(5), rnd, old.clubId).also { it.age = 19 + rnd.nextInt(3) }
        }
        startSeason(c, rnd)
        validLineup(c)
        news(c, tr("Season ${c.season} begins. Come on ${c.userClub.name}!", "Inizia la stagione ${c.season}. Forza ${c.userClub.name}!"))
    }

    // ---------- Mercato ----------

    fun market(c: Career): List<Player> = c.market.mapNotNull { c.player(it) }

    fun refreshMarket(c: Career, rnd: Random) {
        c.players.removeAll { it.clubId < 0 }
        val roles = listOf(Role.GK, Role.DF, Role.DF, Role.DF, Role.MF, Role.MF, Role.MF, Role.FW, Role.FW, Role.FW, Role.MF, Role.FW)
        c.market = roles.map { role ->
            val p = newPlayer(c, role, 62 + rnd.nextInt(20), rnd, -1)
            c.players += p
            p.id
        }.toMutableList()
    }

    fun buyPrice(p: Player) = value(p)
    fun sellPrice(p: Player) = (value(p) * 0.85 / 5000).roundToLong() * 5000

    fun buy(c: Career, id: Int): String? {
        val p = c.player(id) ?: return tr("Player not available", "Giocatore non disponibile")
        if (p.clubId >= 0) return tr("Player not available", "Giocatore non disponibile")
        if (c.squad().size >= SQUAD_MAX) return tr("Squad full ($SQUAD_MAX players): sell someone first", "Rosa piena ($SQUAD_MAX giocatori): vendi qualcuno prima")
        val price = buyPrice(p)
        if (c.coins < price) return tr("Not enough coins", "Monete insufficienti")
        c.coins -= price
        p.number = freeNumber(c, c.userClubId, p.role)
        p.clubId = c.userClubId
        c.market.remove(id)
        progress(c, MissionType.BUY, 1)
        addXp(c, 30)
        news(c, tr("Signed ${p.name} (${p.role.short}, ★${p.rating}) for ${formatCoins(price)}.", "Acquistato ${p.name} (${p.role.short}, ★${p.rating}) per ${formatCoins(price)}."))
        return null
    }

    fun sell(c: Career, id: Int): String? {
        val p = c.player(id) ?: return tr("Player not found", "Giocatore non trovato")
        if (p.clubId != c.userClubId) return tr("Not one of your players", "Non è un tuo giocatore")
        if (c.squad().size <= SQUAD_MIN) return tr("You need at least $SQUAD_MIN players in the squad", "Servono almeno $SQUAD_MIN giocatori in rosa")
        if (p.role == Role.GK && c.squad().count { it.role == Role.GK } <= 1) return tr("You can't be left without a goalkeeper", "Non puoi restare senza portiere")
        val price = sellPrice(p)
        c.coins += price
        c.players.remove(p)
        c.lineup.remove(id)
        validLineup(c)
        news(c, tr("Sold ${p.name} for ${formatCoins(price)}.", "Ceduto ${p.name} per ${formatCoins(price)}."))
        return null
    }

    // ---------- Allenamento ----------

    fun trainingCost(p: Player) = 20_000L + (p.rating - 50).coerceAtLeast(0) * 1_500L

    /** Allena un giocatore: costa monete e forma, può alzare la valutazione fino al potenziale. */
    fun train(c: Career, id: Int, rnd: Random = Random.Default): String {
        val p = c.player(id) ?: return tr("Player not found", "Giocatore non trovato")
        if (c.trainingLeft <= 0) return tr("No sessions left today: come back tomorrow or use 10 gems", "Sessioni di oggi finite: torna domani o usa 10 gemme")
        val cost = trainingCost(p)
        if (c.coins < cost) return tr("Not enough coins", "Monete insufficienti")
        if (p.fitness < 40) return tr("${p.name} is too tired to train", "${p.name} è troppo stanco per allenarsi")
        c.coins -= cost
        c.trainingLeft--
        p.trainedTimes++
        p.fitness = (p.fitness - 10).coerceAtLeast(30)
        progress(c, MissionType.TRAIN, 1)
        addXp(c, 20)
        val gap = p.potential - p.rating
        val chance = when { gap >= 6 -> 1.0; gap >= 3 -> 0.7; gap >= 1 -> 0.4; else -> 0.0 }
        return if (rnd.nextDouble() < chance) {
            p.rating++
            tr("${p.name} improves: ★${p.rating}!", "${p.name} migliora: ★${p.rating}!")
        } else if (gap <= 0) tr("${p.name} has reached his full potential", "${p.name} ha raggiunto il suo potenziale massimo")
        else tr("Good session, but ${p.name} hasn't improved yet", "Buona sessione, ma ${p.name} non è ancora migliorato")
    }

    fun buyTraining(c: Career): String? {
        if (c.gems < 10) return tr("Not enough gems", "Gemme insufficienti")
        c.gems -= 10; c.trainingLeft++
        return null
    }

    /** Recupero: riporta la forma di tutta la rosa a 100 per 15 gemme. */
    fun recovery(c: Career): String? {
        if (c.gems < 15) return tr("Not enough gems", "Gemme insufficienti")
        c.gems -= 15
        c.squad().forEach { it.fitness = 100 }
        return null
    }

    // ---------- Giorno, missioni, rivals, eventi ----------

    fun dailyReset(c: Career, today: String, week: String, rnd: Random = Random.Default) {
        if (c.day != today) {
            c.day = today
            c.trainingLeft = TRAININGS_PER_DAY
            c.rivalsLeft = RIVALS_PER_DAY
            c.missions = listOf(
                Mission(MissionType.WIN, tr("Win 1 match", "Vinci 1 partita"), 1, 40_000, 5),
                Mission(MissionType.GOALS, tr("Score 4 goals", "Segna 4 gol"), 4, 30_000, 5),
                Mission(MissionType.TRAIN, tr("Train 2 players", "Allena 2 giocatori"), 2, 25_000, 5),
                Mission(MissionType.BUY, tr("Sign 1 player", "Acquista 1 giocatore"), 1, 20_000, 5),
                Mission(MissionType.RIVALS, tr("Play 2 Rivals challenges", "Gioca 2 sfide Rivals"), 2, 20_000, 10),
                Mission(MissionType.PLAY, tr("Play 2 matches", "Gioca 2 partite"), 2, 30_000, 5),
            ).shuffled(rnd).take(4).toMutableList()
        }
        if (c.eventWeek != week) { c.eventWeek = week; c.eventStage = 0 }
    }

    fun progress(c: Career, type: MissionType, amount: Int) {
        c.missions.filter { it.type == type && !it.claimed }.forEach { it.progress = (it.progress + amount).coerceAtMost(it.target) }
    }

    fun claim(c: Career, index: Int): String? {
        val m = c.missions.getOrNull(index) ?: return tr("Mission not found", "Missione non trovata")
        if (!m.done || m.claimed) return tr("Mission not completed", "Missione non completata")
        m.claimed = true
        c.coins += m.coins; c.gems += m.gems
        addXp(c, 50)
        return null
    }

    fun claimGemBonus(c: Career, today: String): Boolean {
        if (c.gemBonusDay == today) return false
        c.gemBonusDay = today
        c.gems += 20
        return true
    }

    /** Undici di fantasia per avversari Rivals ed Eventi (non entrano nella carriera). */
    fun guestPlayers(seed: Int, strength: Int): List<Player> {
        val r = Random(seed)
        val roles = listOf(Role.GK) + List(4) { Role.DF } + List(3) { Role.MF } + List(3) { Role.FW }
        return roles.mapIndexed { i, role ->
            Player(-1000 - seed * 20 - i, "${Names.first.random(r)} ${Names.last.random(r)}", role, strength, strength, 24, i + 1, -99)
        }
    }

    fun rivalPoints(r: Rival) = 600 + r.strength * 8 + r.trophies * 15

    fun rivalsRanking(c: Career): List<Pair<String, Int>> {
        val list = c.rivals.map { "${it.manager} · ${it.club}" to rivalPoints(it) } + (tr("You · ${c.userClub.name}", "Tu · ${c.userClub.name}") to c.rivalsPoints)
        return list.sortedByDescending { it.second }
    }

    fun playRival(c: Career, rivalId: Int, rnd: Random = Random.Default): Outcome? {
        if (c.rivalsLeft <= 0) return null
        val rv = c.rivals.first { it.id == rivalId }
        c.rivalsLeft--
        val me = side(c, c.userClubId)
        val opp = Side(-100 - rv.id, rv.club, rv.short, rv.primary, rv.secondary, rv.badge, rv.strength.toDouble(), rv.strength.toDouble(),
            listOf(Mentality.BALANCED, Mentality.ATTACKING, Mentality.DEFENSIVE)[rv.id % 3], guestPlayers(100 + rv.id, rv.strength))
        val r = MatchEngine.play(me, opp, rnd, needWinner = false, neutral = true)
        val o0 = Outcome(r, true, "Rivals · vs ${rv.manager}", 0, 0, 0)
        val pts = when { o0.won -> 25; o0.lost -> -15; else -> 5 }
        c.rivalsPoints = (c.rivalsPoints + pts).coerceAtLeast(0)
        if (o0.won) c.rivalsWins++
        val coins = when { o0.won -> 35_000L; o0.lost -> 5_000L; else -> 15_000L }
        val gems = if (o0.won) 5 else 0
        c.coins += coins; c.gems += gems
        me.players.forEach { it.fitness = (it.fitness - 6).coerceAtLeast(35) }
        progress(c, MissionType.RIVALS, 1)
        val xp = if (o0.won) 50 else 15
        addXp(c, xp)
        return o0.copy(coins = coins, gems = gems, xp = xp, note = tr("Rivals points: ${if (pts >= 0) "+" else ""}$pts (total ${c.rivalsPoints})", "Punti Rivals: ${if (pts >= 0) "+" else ""}$pts (totale ${c.rivalsPoints})"))
    }

    val eventNames: List<String> get() = listOf(tr("Winter Trophy", "Trofeo d'Inverno"), tr("Stars Cup", "Coppa delle Stelle"), tr("Night Tournament", "Torneo della Notte"), tr("Summer Super Cup", "Supercoppa Estiva"))

    fun eventName(c: Career): String = eventNames[(c.eventWeek.hashCode() and 0x7fffffff) % eventNames.size]

    fun eventActive(c: Career) = c.eventStage < EVENT_STRENGTH.size

    fun playEvent(c: Career, rnd: Random = Random.Default): Outcome? {
        if (!eventActive(c)) return null
        val stage = c.eventStage
        val s = EVENT_STRENGTH[stage]
        val opp = Side(-50 - stage, listOf(tr("All Stars Bronze", "All Stars Bronzo"), tr("All Stars Silver", "All Stars Argento"), tr("All Stars Gold", "All Stars Oro"))[stage], listOf("ASB", "ASA", "ASO")[stage],
            listOf(0xFFB87333, 0xFFB0BEC5, 0xFFFFC107)[stage], 0xFF111111, 5, s, s,
            players = guestPlayers(200 + stage + (c.eventWeek.hashCode() and 0xff), s.toInt()))
        val r = MatchEngine.play(side(c, c.userClubId), opp, rnd, needWinner = true, neutral = true)
        val o0 = Outcome(r, true, tr("${eventName(c)} · Round ${stage + 1}/3", "${eventName(c)} · Turno ${stage + 1}/3"), 0, 0, 0)
        return if (o0.won) {
            c.eventStage++
            val gems = EVENT_GEMS[stage]
            c.gems += gems
            addXp(c, 70)
            o0.copy(gems = gems, xp = 70, note = if (c.eventStage == 3) tr("Event completed! Come back next week.", "Evento completato! Torna la prossima settimana.") else tr("Round cleared!", "Turno superato!"))
        } else {
            addXp(c, 20)
            o0.copy(xp = 20, note = tr("Knocked out: you can retry this round whenever you like.", "Eliminato: puoi riprovare questo turno quando vuoi."))
        }
    }

    // ---------- Varie ----------

    fun addXp(c: Career, xp: Int) {
        val before = c.level
        c.xp += xp
        if (c.level > before) {
            c.gems += 10 * (c.level - before)
            news(c, tr("Level ${c.level} reached! +${10 * (c.level - before)} gems", "Livello ${c.level} raggiunto! +${10 * (c.level - before)} gemme"))
        }
    }

    fun news(c: Career, text: String) {
        c.news.add(0, NewsItem(text, c.day))
        while (c.news.size > 30) c.news.removeAt(c.news.size - 1)
    }
}

fun formatCoins(v: Long): String {
    val s = v.toString()
    val sb = StringBuilder()
    s.reversed().forEachIndexed { i, ch -> if (i > 0 && i % 3 == 0 && ch != '-') sb.append('.'); sb.append(ch) }
    return sb.reverse().toString()
}

fun shortCoins(v: Long): String = when {
    v >= 1_000_000 -> String.format(java.util.Locale.ITALY, "%.1fM", v / 1_000_000.0).replace(",0M", "M")
    v >= 1_000 -> "${v / 1000}K"
    else -> v.toString()
}
