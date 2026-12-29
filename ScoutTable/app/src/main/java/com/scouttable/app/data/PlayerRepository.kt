// Copyright © Roberto Di Flumeri
package com.scouttable.app.data

import com.scouttable.app.data.importexport.PlayerImportRow
import com.scouttable.app.data.lookup.primaryRole
import com.scouttable.app.data.ranking.PlayerScoring
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class PlayerRepository(
    private val dao: PlayerDao,
    private val reviewPrefs: ReviewPrefs,
) {
    fun observePlayers(sport: Sport): Flow<List<Player>> = dao.observeBySport(sport)

    fun observePlayer(sport: Sport, id: String): Flow<Player?> = dao.observeById(sport, id)


    fun observeFlaggedForReview(sport: Sport): Flow<List<Player>> = dao.observeFlaggedForReview(sport)

    suspend fun exportPlayers(sport: Sport): List<Player> = dao.getAllBySport(sport)

    /**
     * "Genera nuova lista" e "Aggiorna nuova lista": entrambe aggiungono in coda alla tabella
     * esistente. Se un giocatore è già presente (stesso id, oppure stesso nome+nazione) viene
     * aggiornato con le informazioni nuove invece di creare un duplicato; se non c'è ancora,
     * viene inserito. Non si cancella mai la lista precedente.
     */
    suspend fun generateList(sport: Sport, rows: List<PlayerImportRow>) = updateList(sport, rows)

    suspend fun updateList(sport: Sport, rows: List<PlayerImportRow>) {
        val now = System.currentTimeMillis()
        val toWrite = rows.map { row -> resolve(sport, row, findExisting(sport, row), now) }
        dao.upsertAll(toWrite)
    }

    /**
     * Anteprima di un aggiornamento senza salvare: il giocatore com'è adesso e come diventerebbe
     * con [row] (stesse regole di [updateList]: stemma tenuto o prestato, stato, stella...). Per la
     * revisione del singolo giocatore, che mostra le differenze prima di confermare.
     */
    suspend fun previewUpdate(sport: Sport, row: PlayerImportRow): Pair<Player?, Player> {
        val existing = findExisting(sport, row)
        return existing to resolve(sport, row, existing, System.currentTimeMillis())
    }

    /** Il [Player] che [updateList] salverebbe per [row], dato il giocatore [existing] già in lista. */
    private suspend fun resolve(sport: Sport, row: PlayerImportRow, existing: Player?, now: Long): Player {
        val id = existing?.id ?: row.id ?: UUID.randomUUID().toString()
        // Settore: quello letto dalla fonte, altrimenti quello già salvato (anche spostato a mano).
        // Club senza la sigla di 3 lettere che alcune fonti attaccano al nome (vedi ClubNames.clean).
        val row = row.copy(
            femminile = row.femminile ?: existing?.femminile,
            carrieraMigliore = com.scouttable.app.data.lookup.ClubNames.clean(row.carrieraMigliore),
            secondLogoClub = com.scouttable.app.data.lookup.ClubNames.clean(row.secondLogoClub),
            // Mai uno stato USA al posto della nazione ("Texas" -> "United States").
            nazione = com.scouttable.app.data.lookup.normalizeBirthCountry(row.nazione),
        )
        // "Visionato" non arriva mai da una ricerca automatica (nessuna fonte può saperlo):
        // va preservato dal giocatore esistente, altrimenti ogni "Genera"/"Aggiorna" lo
        // azzererebbe silenziosamente per chi era già stato segnato come visionato dal vivo.
        val resolvedRow = row.copy(
            // Stemma, in ordine:
            // 1. club invariato e stemma già salvato (magari messo a mano): vince sempre, così un
            //    "Aggiorna" non lo cancella;
            // 2. lo stemma trovato dalla ricerca, se è davvero uno stemma;
            // 3. lo stemma dello stesso club preso da un altro giocatore già in lista (anche messo
            //    a mano), così uno stemma recuperato una volta vale per tutti;
            // 4. solo alla fine la foto del giocatore che Wikipedia/TheSportsDB danno al posto
            //    dello stemma mancante, o quello che c'era se la ricerca non dà né club né immagine.
            // Club cambiato e stemma nuovo non trovato: mai lo stemma del club precedente.
            logoPath = existing?.logoPath?.takeIf {
                it.isNotBlank() && sameClub(existing.carrieraMigliore, row.carrieraMigliore) && !looksLikePlayerPhoto(it)
            }
                ?: row.logoPath?.takeIf { it.isNotBlank() && !looksLikePlayerPhoto(it) }
                ?: borrowClubLogo(sport, row.carrieraMigliore)
                ?: row.logoPath?.takeIf { it.isNotBlank() }
                ?: existing?.logoPath?.takeIf { it.isNotBlank() && row.carrieraMigliore.isBlank() },
            secondLogoPath = existing?.secondLogoPath?.takeIf {
                it.isNotBlank() && sameClub(existing.secondLogoClub, row.secondLogoClub)
            }
                ?: row.secondLogoPath?.takeIf { it.isNotBlank() }
                ?: borrowClubLogo(sport, row.secondLogoClub),
            stato = resolveStato(row.stato, existing?.stato),
            // Wikipedia elenca spesso più ruoli separati da virgola: si tiene sempre il primo.
            ruolo = primaryRole(row.ruolo),
        )
        // La stella non è più un flag puramente manuale: viene ricalcolata da zero ad ogni
        // "Genera"/"Aggiorna lista" in base al rendimento del giocatore (vedi
        // PlayerScoring.computeStar), sovrascrivendo un eventuale tocco manuale precedente
        // dell'utente da "Modifica giocatore" — comportamento richiesto esplicitamente, invece
        // di preservare "existing?.star" come si faceva prima per "visionato" qui sopra.
        // "Scouting" è manuale come "visionato": un Genera/Aggiorna non deve azzerarlo.
        val player = resolvedRow.toPlayer(sport, now, id = id, visionato = existing?.visionato ?: false, star = false)
            .copy(
                scouting = existing?.scouting ?: false,
                visionatoVideo = existing?.visionatoVideo ?: false,
                reviewTurnAt = existing?.reviewTurnAt ?: 0,
                aspetto = existing?.aspetto,
            )
        return player.copy(star = PlayerScoring.computeStar(player))
    }

    /**
     * Il giocatore già in lista che corrisponde a [row], se c'è: stesso id, stesso nome+nazione,
     * stesso link di origine o stesso nome+anno. Usata sia per chiedere conferma prima di
     * aggiornare (schermata "Genera lista") sia da [updateList], così le due cose coincidono.
     */
    suspend fun findExisting(sport: Sport, row: PlayerImportRow): Player? =
        row.id?.let { dao.findById(sport, it) }
            ?: dao.findByNomeNazione(sport, row.nome, com.scouttable.app.data.lookup.normalizeBirthCountry(row.nazione))
            ?: row.proballersUrl?.takeIf { it.isNotBlank() }?.let { dao.findBySourceUrl(sport, it) }
            ?: dao.findByNomeAnno(sport, row.nome, row.anno)
            ?: findByNormalizedName(sport, row)

    /**
     * Stesso nome scritto con o senza accenti ("Andres Iniesta" salvato da TheSportsDB, "Andrés
     * Iniesta" dalla voce Wikipedia) e stesso anno di nascita: è lo stesso giocatore. Senza,
     * rigenerarlo da link creava un doppione invece di proporre l'aggiornamento.
     */
    private suspend fun findByNormalizedName(sport: Sport, row: PlayerImportRow): Player? {
        if (row.anno == 0) return null
        val key = com.scouttable.app.data.lookup.normalizeForMatch(row.nome)
        if (key.isBlank()) return null
        // Solo i giocatori dello stesso anno: prima si caricava tutta la lista per ogni riga
        // incollata, e con migliaia di schede la generazione rallentava parecchio.
        return dao.findByAnno(sport, row.anno).firstOrNull {
            com.scouttable.app.data.lookup.normalizeForMatch(it.nome) == key
        }
    }

    /** Stesso club ignorando maiuscole e spazi; un club vuoto nella ricerca conta come invariato. */
    private fun sameClub(old: String, found: String): Boolean =
        found.isBlank() || old.trim().equals(found.trim(), ignoreCase = true) ||
            com.scouttable.app.data.lookup.ClubNames.same(old, found)

    private suspend fun borrowClubLogo(sport: Sport, club: String): String? {
        if (club.isBlank()) return null
        val key = com.scouttable.app.data.lookup.ClubNames.key(club)
        if (key.isEmpty()) return null
        // Stesso club anche se scritto diversamente ("Barcellona"/"Barcelona", "PSG"/"Paris
        // Saint-Germain"). Si scartano le foto e si preferiscono gli stemmi messi a mano (file
        // locali) a quelli scaricati.
        return dao.findClubLogos(sport)
            .filter { com.scouttable.app.data.lookup.ClubNames.key(it.club) == key }
            .map { it.logo }
            .filterNot(::looksLikePlayerPhoto)
            .minByOrNull { if (it.startsWith("http", ignoreCase = true)) 1 else 0 }
    }

    /**
     * Stato dopo un Genera/Aggiorna/Revisione. "Svincolato" diventa sempre "Attivo" (richiesto
     * esplicitamente: uno svincolato è comunque in attività), anche se era già in lista così.
     * Una ricerca senza stato non cancella quello che c'era; senza nessuno stato si usa "Attivo".
     */
    private fun resolveStato(found: String, existing: String?): String {
        val stato = found.ifBlank { existing.orEmpty() }
        return if (stato.isBlank() || stato == PlayerStatus.SVINCOLATO) PlayerStatus.ATTIVO else stato
    }

    /** Modifica manuale di un singolo giocatore (schermata "Mostra lista" / "Revisione"). */
    /** Sposta il giocatore nel settore maschile o femminile ([Player.femminile]). */
    suspend fun setFemale(player: Player, female: Boolean) = updatePlayer(
        player.copy(femminile = female),
    )

    suspend fun updatePlayer(player: Player) = dao.upsertOne(player.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deletePlayer(id: String) = dao.deleteById(id)

    /** Duplicati certi, possibili duplicati e omonimi di [sport] (vedi [PlayerDuplicates]); niente viene eliminato. */
    suspend fun findDuplicates(sport: Sport): DuplicateReport {
        val players = dao.getAllBySport(sport)
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { PlayerDuplicates.report(players) }
    }

    /** Elimina i duplicati dei gruppi confermati dall'utente: in ogni gruppo resta solo la scheda
     *  scelta, che eredita stella/scouting/visionato delle altre. Restituisce quante schede ha eliminato. */
    suspend fun removeDuplicates(groups: List<DuplicateGroup>): Int {
        if (groups.isEmpty()) return 0
        // Un giocatore può stare in un gruppo certo e in uno possibile: se la scheda da tenere di
        // un gruppo è già stata eliminata da un altro gruppo, quel gruppo si salta.
        val deleted = mutableSetOf<String>()
        val kept = mutableListOf<Player>()
        groups.forEach { g ->
            if (g.keepId in deleted) return@forEach
            kept.removeAll { k -> g.remove.any { it.id == k.id } }
            kept += PlayerDuplicates.merged(g)
            deleted += g.remove.map { it.id }
        }
        dao.upsertAll(kept)
        val ids = deleted.toList()
        ids.chunked(500).forEach { dao.deleteByIds(it) }
        return ids.size
    }

    /**
     * Correzione stemmi: chi non ha lo stemma, o ha la foto del giocatore al suo posto, prende lo
     * stemma di un compagno dello stesso club già in lista (anche se il club è scritto in modo
     * diverso, vedi ClubNames). Gli atleti hanno la foto e non vengono toccati. Restituisce quanti
     * giocatori sono stati corretti.
     */
    suspend fun fixClubLogos(sport: Sport): Int {
        val crests = dao.findClubLogos(sport)
            .filterNot { looksLikePlayerPhoto(it.logo) }
            .groupBy { com.scouttable.app.data.lookup.ClubNames.key(it.club) }
            .filterKeys { it.isNotEmpty() }
            .mapValues { (_, logos) -> logos.map { it.logo }.minBy { if (it.startsWith("http", ignoreCase = true)) 1 else 0 } }
        var fixed = 0
        dao.getAllBySport(sport).forEach { p ->
            val current = p.logoPath
            if (!current.isNullOrBlank() && !looksLikePlayerPhoto(current)) return@forEach
            val crest = crests[com.scouttable.app.data.lookup.ClubNames.key(p.carrieraMigliore)] ?: return@forEach
            dao.setLogo(p.id, crest)
            fixed++
        }
        return fixed
    }

    /**
     * Toglie dai club già salvati la sigla di 3 lettere maiuscole che le revisioni aggiungevano
     * accanto al nome (vedi ClubNames.clean) e riporta alla nazione gli stati USA salvati al suo posto
     * ("Texas" -> "United States"). Eseguita all'avvio: restituisce quanti giocatori ha corretto.
     */
    suspend fun cleanClubCodes(): Int {
        var fixed = 0
        Sport.entries.forEach { sport ->
            dao.getAllBySport(sport).forEach { p ->
                val club = com.scouttable.app.data.lookup.ClubNames.clean(p.carrieraMigliore)
                val second = com.scouttable.app.data.lookup.ClubNames.clean(p.secondLogoClub)
                val nazione = com.scouttable.app.data.lookup.normalizeBirthCountry(p.nazione)
                if (club != p.carrieraMigliore || second != p.secondLogoClub || nazione != p.nazione) {
                    dao.upsertOne(p.copy(carrieraMigliore = club, secondLogoClub = second, nazione = nazione))
                    fixed++
                }
            }
        }
        return fixed
    }

    /** Svuota l'intera lista di uno sport (bottone "Svuota lista" in "Mostra lista"): irreversibile. */
    suspend fun deleteAllPlayers(sport: Sport) = dao.deleteAllBySport(sport)

    /** Segna un giocatore come revisionato adesso (basta aprirlo da "Revisione"): non ricomparirà
     * per [ReviewPrefs.REVIEW_INTERVAL_MILLIS]. */
    suspend fun clearReviewFlag(playerId: String) = dao.clearReview(playerId, System.currentTimeMillis())

    /** Aprendo la scheda di un giocatore lo si considera visionato (solo all'apertura, non da liste o ricerche). */
    suspend fun markVisionato(playerId: String) = dao.markVisionato(playerId)

    /** MotoGP/F1: salva il logo della scuderia su tutti i suoi piloti che non ce l'hanno ancora. */
    suspend fun setTeamLogo(sport: Sport, team: String, logo: String) = dao.setTeamLogo(sport, team, logo)

    /** MotoGP: scuderia e logo di un pilota importato senza squadra. */
    suspend fun setRiderTeam(playerId: String, team: String, logo: String?) = dao.setRiderTeam(playerId, team, logo)

    /** Il turno di revisione è passato senza aggiornare (fonte non trovata o modifiche rifiutate). */
    suspend fun releaseReviewTurn(playerId: String) = dao.releaseReviewTurn(playerId, System.currentTimeMillis())

    /** Aspetto dell'avatar 3D scelto a mano; null = torna a quello automatico. */
    suspend fun setAspetto(playerId: String, aspetto: String?) = dao.setAspetto(playerId, aspetto)

    suspend fun setVisionatoVideo(playerId: String, value: Boolean) = dao.setVisionatoVideo(playerId, value)

    /** Da eseguire ogni giorno (WorkManager) o a mano ("Esegui ora"): segnala i giocatori non ritirati
     * la cui ultima revisione risale ad almeno 30 giorni fa (vedi [PlayerDao.flagActiveForReview]),
     * a blocchi di al massimo [ReviewPrefs.REVIEW_BATCH_SIZE] in coda alla volta.
     * Restituisce quanti ne sono stati segnalati adesso. */
    suspend fun flagDueForReview(sport: Sport): Int {
        // La coda resta di al massimo REVIEW_BATCH_SIZE giocatori: ne entrano altri quando quelli
        // segnalati vengono revisionati oppure dopo REVIEW_TURN_MILLIS, così il turno tocca a tutti.
        val now = System.currentTimeMillis()
        dao.dropNotReviewable(sport)
        val waiting = dao.countWaitingForReview(sport, now, ReviewPrefs.REVIEW_INTERVAL_MILLIS)
        if (waiting > 0) dao.yieldReviewTurns(sport, now, now - ReviewPrefs.REVIEW_TURN_MILLIS, waiting)
        val freeSlots = ReviewPrefs.REVIEW_BATCH_SIZE - dao.countFlaggedForReview(sport)
        val flagged = if (freeSlots <= 0) 0 else {
            dao.flagActiveForReview(sport, now, ReviewPrefs.REVIEW_INTERVAL_MILLIS, freeSlots)
        }
        reviewPrefs.markRunNow(sport)
        return flagged
    }

    /** Tutti i giocatori attualmente in attesa di revisione (per la notifica). */
    suspend fun getFlaggedForReview(sport: Sport): List<Player> = dao.getFlaggedForReview(sport)

    private fun PlayerImportRow.toPlayer(sport: Sport, now: Long, id: String, visionato: Boolean, star: Boolean) = Player(
        id = id,
        sport = sport,
        nome = nome,
        anno = anno,
        carrieraMigliore = carrieraMigliore,
        stato = stato,
        nazione = nazione,
        logoPath = logoPath,
        ruolo = ruolo,
        presenze = presenze,
        punteggio = punteggio,
        assist = assist,
        competizione = competizione,
        golSubiti = golSubiti,
        presenzeNazionale = presenzeNazionale,
        punteggioNazionale = punteggioNazionale,
        assistNazionale = assistNazionale,
        rimbalzi = rimbalzi,
        palleRecuperate = palleRecuperate,
        tiriDaDue = tiriDaDue,
        tiriDaTre = tiriDaTre,
        rimbalziNazionale = rimbalziNazionale,
        palleRecuperateNazionale = palleRecuperateNazionale,
        tackle = tackle,
        golEvitati = golEvitati,
        golSubitiNazionale = golSubitiNazionale,
        percentualeTiriDaDue = percentualeTiriDaDue,
        percentualeTiriDaTre = percentualeTiriDaTre,
        proballersUrl = proballersUrl,
        updatedAt = now,
        needsReview = false,
        lastReviewedAt = now,
        secondLogoClub = secondLogoClub,
        secondLogoPath = secondLogoPath,
        secondLogoPeriodo = secondLogoPeriodo,
        secondLogoPresenze = secondLogoPresenze,
        secondLogoGol = secondLogoGol,
        giovanili = giovanili,
        secondLogoEff = secondLogoEff,
        effMedio = effMedio,
        minutiCarriera = minutiCarriera,
        minutiNazionale = minutiNazionale,
        college = college,
        visionato = visionato,
        star = star,
        femminile = femminile ?: false,
    )
}

private val photoExtensionRegex = Regex("""\.(jpe?g|webp)$""", RegexOption.IGNORE_CASE)

/**
 * Vero se [url] è (quasi certamente) una foto del giocatore e non uno stemma: le foto arrivano da
 * Wikipedia/Wikimedia o dalla cartella "player" di TheSportsDB e sono JPEG, mentre gli stemmi sono
 * SVG/PNG ("…/Logo.svg.png") o stanno nella cartella "team" di TheSportsDB. Le immagini scelte a
 * mano dall'utente (file locali) non sono URL e non vengono mai considerate foto.
 */
internal fun looksLikePlayerPhoto(url: String): Boolean {
    val lower = url.lowercase()
    if (!lower.startsWith("http")) return false
    if (lower.contains("thesportsdb.com") && lower.contains("/player/")) return true
    return (lower.contains("wikimedia.org") || lower.contains("wikipedia.org")) &&
        photoExtensionRegex.containsMatchIn(lower.substringBefore('?'))
}
