package com.scouttable.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class Sport {
    BASKET,
    CALCIO,
    // Leghe minori italiane (es. Serie B/C/D regionali, giocatori generati da playbasket.it): tutte
    // le funzioni del basket tranne i Detentori, con una lista di giocatori separata.
    BASKET_REGIONALE,
    // Sport individuali (vedi com.scouttable.app.data.athlete): atleti letti dalla voce
    // it.wikipedia.org, stesse funzioni di basket e calcio con statistiche e schermate proprie.
    // (La lotta olimpica, LOTTA, è stata tolta: i suoi atleti vengono cancellati dalla migrazione 15->16.)
    MOTOGP,
    FORMULA1,
    // Sport da combattimento, raccolti sotto la card "Lotta" della schermata iniziale: ognuno ha
    // la sua lista e le sue schermate.
    PUGILATO,
    MMA,
    KICKBOXING,
    SUMO,
    WRESTLING,
    // Sport di squadra letti da Wikipedia come gli sport individuali (card proprie, fuori da
    // "Lotta"): statistiche di carriera del giocatore, classifiche di efficienza, campo.
    FOOTBALL,
    RUGBY,
    HOCKEY,
    // Altri sport con le stesse schermate degli sport di squadra (card proprie): statistiche da
    // it.wikipedia (e dall'infobox inglese per il baseball), completabili a mano o da un'immagine.
    BASEBALL,
    CALCIO_A_5,
    BASKET_3X3,
    BEACH_SOCCER,
    PALLAVOLO,
    CICLISMO;

    val label: String get() = when (this) {
        BASKET -> "Basket"
        CALCIO -> "Calcio"
        BASKET_REGIONALE -> "Basket regionale"
        MOTOGP -> "MotoGP"
        FORMULA1 -> "Formula 1"
        PUGILATO -> "Pugilato"
        MMA -> "MMA"
        KICKBOXING -> "Kickboxing"
        SUMO -> "Sumo"
        WRESTLING -> "Wrestling"
        FOOTBALL -> "Football americano"
        RUGBY -> "Rugby"
        HOCKEY -> "Hockey"
        BASEBALL -> "Baseball"
        CALCIO_A_5 -> "Calcio a 5"
        BASKET_3X3 -> "Basket 3vs3"
        BEACH_SOCCER -> "Beach soccer"
        PALLAVOLO -> "Pallavolo"
        CICLISMO -> "Ciclismo"
    }

    /** true per entrambe le sezioni basket: stesse statistiche, classifiche e schermate. */
    val isBasket: Boolean get() = this == BASKET || this == BASKET_REGIONALE

    /** true per gli sport da combattimento (sotto la card "Lotta"): incontri, vittorie, sconfitte, KO;
     *  classifiche separate maschili e femminili. */
    val isCombat: Boolean get() = this in COMBAT

    /** true per Football americano, Rugby e Hockey: giocatori di squadra con le statistiche di
     *  carriera lette da Wikipedia (vedi com.scouttable.app.data.athlete.TeamSportStats). */
    val isTeamSport: Boolean get() = this in TEAM_SPORTS

    /** true per gli sport gestiti con le schermate "atleta" (combattimento, MotoGP, Formula 1,
     *  Football, Rugby, Hockey): dati da Wikipedia invece che dalle fonti di basket e calcio. */
    val isAthlete: Boolean get() = isCombat || isMotor || isTeamSport

    companion object {
        /** Le sotto-card della card "Lotta", nell'ordine mostrato. */
        val COMBAT = listOf(PUGILATO, MMA, KICKBOXING, SUMO, WRESTLING)

        /** Gli sport di squadra letti da Wikipedia, nell'ordine delle card. */
        val TEAM_SPORTS = listOf(FOOTBALL, RUGBY, HOCKEY, BASEBALL, CALCIO_A_5, BASKET_3X3, BEACH_SOCCER, PALLAVOLO, CICLISMO)
    }

    /** true per MotoGP e Formula 1: gare, punti, podi, pole e giri veloci. */
    val isMotor: Boolean get() = this == MOTOGP || this == FORMULA1
}

class SportConverter {
    @TypeConverter
    fun fromSport(sport: Sport): String = sport.name

    @TypeConverter
    fun toSport(value: String): Sport = Sport.valueOf(value)
}

@Entity(tableName = "players")
data class Player(
    @PrimaryKey val id: String,
    val sport: Sport,
    val nome: String,
    val anno: Int,
    val carrieraMigliore: String,
    val stato: String,
    val nazione: String,
    val logoPath: String?,
    /** Ruolo in campo (es. "Forward", "Point Guard"). */
    val ruolo: String = "",
    /** Somma totale presenze in carriera (Wikipedia per il calcio, Proballers per il basket). */
    val presenze: Int = 0,
    /** Somma totale realizzazioni in carriera: gol per il calcio, punti per il basket. */
    val punteggio: Int = 0,
    /** Somma totale assist in carriera. */
    val assist: Int = 0,
    /** Competizione massima disputata (es. "Serie A", "NBA"). */
    val competizione: String = "",
    /** Gol subiti in carriera (solo portieri, calcio): da statmuse.com (colonna "GC"), con inserimento manuale come correzione/fallback. */
    val golSubiti: Int = 0,
    /** Presenze in Nazionale (calcio: da Wikipedia; basket: da Proballers se l'URL è stato fornito). */
    val presenzeNazionale: Int = 0,
    /** Realizzazioni in Nazionale: gol per il calcio, punti per il basket. */
    val punteggioNazionale: Int = 0,
    /** Assist in Nazionale (solo basket). */
    val assistNazionale: Int = 0,
    /** Rimbalzi totali in carriera (basket): Proballers/Wikipedia/Basketball-Reference. */
    val rimbalzi: Int = 0,
    /** Palle recuperate totali in carriera (basket): solo Basketball-Reference, nessun'altra fonte le traccia. */
    val palleRecuperate: Int = 0,
    /** Non più usato (era il numero di tiri da due realizzati): sostituito da [percentualeTiriDaDue]. */
    val tiriDaDue: Int = 0,
    /** Non più usato (era il numero di tiri da tre realizzati): sostituito da [percentualeTiriDaTre]. */
    val tiriDaTre: Int = 0,
    /** Rimbalzi in Nazionale (basket): da Proballers se l'URL è stato fornito. */
    val rimbalziNazionale: Int = 0,
    /** Palle recuperate in Nazionale (basket): inserimento manuale, nessuna fonte automatica. */
    val palleRecuperateNazionale: Int = 0,
    /** Tackle in carriera (calcio, difensori): da statmuse.com, dati affidabili solo dalle stagioni più recenti (~2014 in poi). */
    val tackle: Int = 0,
    /** Gol evitati in carriera (calcio, difensori): approssimato con le intercettazioni da statmuse.com, stessa limitazione di [tackle]. */
    val golEvitati: Int = 0,
    /** Gol subiti in Nazionale (solo portieri, calcio): inserimento manuale, nessuna fonte automatica trovata (statmuse copre solo il club). */
    val golSubitiNazionale: Int = 0,
    /** Percentuale al tiro da due (0-100, basket, ala grande/playmaker): dalla tabella "Totals" completa di Basketball-Reference (colonna "2P%"), quando disponibile. */
    val percentualeTiriDaDue: Int = 0,
    /** Percentuale al tiro da tre (0-100, basket, guardia/playmaker): dalla tabella "Totals" completa di Basketball-Reference (colonna "3P%"), quando disponibile. */
    val percentualeTiriDaTre: Int = 0,
    /** URL della fonte incollato dall'utente, usato per rifare la stessa ricerca in "Revisione":
     *  la pagina Proballers per il basket, la voce Wikipedia per il calcio (nome storico della
     *  colonna, tenuto per non dover migrare il database). */
    val proballersUrl: String? = null,
    val updatedAt: Long,
    val needsReview: Boolean = false,
    /**
     * Quando il giocatore è stato revisionato l'ultima volta (0 = mai): serve a nascondere un
     * giocatore già aperto in "Revisione" per 30 giorni da quel momento, indipendentemente dal
     * giro di flag mensile globale per sport (vedi [PlayerDao.flagActiveForReview]) — altrimenti
     * chi lo revisiona un giorno prima del prossimo giro mensile se lo ritrova segnalato di nuovo
     * il giorno dopo.
     */
    val lastReviewedAt: Long = 0,
    /** Club del "secondo logo" (periodo/stagione migliore): vedi [com.scouttable.app.data.lookup.BestSpellPicker]
     *  per il calcio, l'Eff più alto di una singola stagione Proballers per il basket. */
    val secondLogoClub: String = "",
    val secondLogoPath: String? = null,
    /** Periodo del secondo logo: intervallo di anni allo spell (calcio, es. "2002–2012") o
     *  etichetta stagione (basket, es. "07-08"). */
    val secondLogoPeriodo: String = "",
    /** Presenze calcio nello spell del secondo logo. */
    val secondLogoPresenze: Int = 0,
    /** Gol calcio nello spell del secondo logo: gol segnati per i ruoli di movimento, gol subiti
     *  per i portieri (il segno nel wikitext di it.wikipedia.org distingue i due casi, vedi
     *  [com.scouttable.app.data.lookup.WikipediaItCareerStats]). */
    val secondLogoGol: Int = 0,
    /** Giovanili (solo calcio): lista JSON di [YouthClub], da it.wikipedia.org. Null/vuoto se non trovate. */
    val giovanili: String? = null,
    /** Eff della stagione Proballers del secondo logo (basket). */
    val secondLogoEff: Int = 0,
    /** Media dell'Eff su tutte le stagioni Proballers (basket): solo valore, nessun logo associato. */
    val effMedio: Int = 0,
    /** Minuti totali di carriera (basket): somma di (MIN medio a partita × GP) per ogni stagione Proballers. */
    val minutiCarriera: Int = 0,
    /** Minuti totali in Nazionale (basket): stessa formula di [minutiCarriera] sulla sezione internazionale Proballers. */
    val minutiNazionale: Int = 0,
    /** College NCAA (basket, solo nome): da Wikipedia {{Infobox basketball biography}}, campo "college". */
    val college: String = "",
    /** Il giocatore è stato visionato dal vivo dallo scout (calcio e basket): flag manuale, nessuna fonte automatica. */
    val visionato: Boolean = false,
    /** Preferito (stella, calcio e basket): flag manuale, impostato dall'utente per segnalare i
     *  giocatori più interessanti; usato per il filtro "Stella", l'emoji sulla card e il grafico
     *  dedicato ai preferiti in Andamento (solo basket). */
    val star: Boolean = false,
    /** Giocatore/atleta "in scouting" (tutti gli sport): flag manuale, con filtro e simbolo in
     *  lista, distinto da [visionato] (che si attiva da solo aprendo la scheda). */
    val scouting: Boolean = false,
    /** Atleta/giocatrice del settore femminile (tutti gli sport tranne le lotte, che usano [ruolo]):
     *  da Wikipedia quando la voce lo dice, altrimenti dalla scelta in "Genera"; spostabile a mano
     *  dalla card. Maschi e femmine hanno classifiche, miglior club e andamento separati. */
    val femminile: Boolean = false,
)

/** Una voce delle giovanili (calcio): club e periodo, senza statistiche. */
data class YouthClub(val club: String, val anni: String)

private const val YOUTH_CLUB_KEY = "club"
private const val YOUTH_ANNI_KEY = "anni"

/** Codifica la lista di giovanili in JSON per la colonna [Player.giovanili]; null se vuota. */
fun encodeYouthClubs(clubs: List<YouthClub>): String? {
    if (clubs.isEmpty()) return null
    val array = org.json.JSONArray()
    clubs.forEach { club ->
        array.put(
            org.json.JSONObject()
                .put(YOUTH_CLUB_KEY, club.club)
                .put(YOUTH_ANNI_KEY, club.anni),
        )
    }
    return array.toString()
}

/** Decodifica [Player.giovanili]; tollerante verso JSON assente/malformato (lista vuota). */
fun decodeYouthClubs(json: String?): List<YouthClub> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching {
        val array = org.json.JSONArray(json)
        (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            YouthClub(obj.optString(YOUTH_CLUB_KEY), obj.optString(YOUTH_ANNI_KEY))
        }
    }.getOrElse { emptyList() }
}

data class ClubCount(
    val club: String,
    val count: Int,
)

/** Stati suggeriti per il campo libero "stato" (usati anche per popolare il filtro). */
object PlayerStatus {
    const val ATTIVO = "Attivo"
    const val INFORTUNATO = "Infortunato"
    const val SVINCOLATO = "Svincolato"
    const val RITIRATO = "Ritirato"

    val suggested = listOf(ATTIVO, INFORTUNATO, SVINCOLATO, RITIRATO)
}
