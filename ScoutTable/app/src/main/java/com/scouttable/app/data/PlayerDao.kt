// Copyright © Roberto Di Flumeri
package com.scouttable.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {

    @Query("SELECT * FROM players WHERE sport = :sport ORDER BY nome ASC")
    fun observeBySport(sport: Sport): Flow<List<Player>>

    @Query("SELECT * FROM players WHERE sport = :sport ORDER BY nome ASC")
    suspend fun getAllBySport(sport: Sport): List<Player>

    @Query("SELECT * FROM players WHERE sport = :sport AND needsReview = 1 ORDER BY nome ASC")
    fun observeFlaggedForReview(sport: Sport): Flow<List<Player>>

    @Query("SELECT * FROM players WHERE sport = :sport AND needsReview = 1 ORDER BY nome ASC")
    suspend fun getFlaggedForReview(sport: Sport): List<Player>

    @Query("SELECT * FROM players WHERE sport = :sport AND id = :id LIMIT 1")
    suspend fun findById(sport: Sport, id: String): Player?

    @Query("SELECT * FROM players WHERE sport = :sport AND id = :id LIMIT 1")
    fun observeById(sport: Sport, id: String): Flow<Player?>

    @Query("SELECT * FROM players WHERE sport = :sport AND nome = :nome AND nazione = :nazione LIMIT 1")
    suspend fun findByNomeNazione(sport: Sport, nome: String, nazione: String): Player?

    // Stesso link di origine (Proballers/Wikipedia/RealGM/FBref): identifica il giocatore anche se
    // nome o nazione sono stati corretti a mano o sono cambiati tra una ricerca e l'altra.
    @Query("SELECT * FROM players WHERE sport = :sport AND proballersUrl = :url LIMIT 1")
    suspend fun findBySourceUrl(sport: Sport, url: String): Player?

    // Stesso nome (senza distinzione maiuscole) e stesso anno di nascita: copre una nazione
    // scritta in modo diverso da due fonti (es. "Bosnia and Herzegovina" / vuota).
    @Query("SELECT * FROM players WHERE sport = :sport AND LOWER(TRIM(nome)) = LOWER(TRIM(:nome)) AND anno = :anno AND anno != 0 LIMIT 1")
    suspend fun findByNomeAnno(sport: Sport, nome: String, anno: Int): Player?

    // Usate per "prestare" lo stemma di un club da un altro giocatore già in lista quando la
    // ricerca automatica non lo trova (vedi PlayerRepository.borrowClubLogo): un club può comparire
    // sia come "carrieraMigliore" (logoPath) sia come "secondLogoClub" (secondLogoPath) di un
    // qualsiasi altro giocatore, quindi entrambe le colonne sono fonti valide dello stesso stemma.
    @Query(
        "SELECT DISTINCT logoPath FROM players WHERE sport = :sport AND logoPath IS NOT NULL AND logoPath != '' " +
            "AND LOWER(TRIM(carrieraMigliore)) = LOWER(TRIM(:club))"
    )
    suspend fun findLogosByCarrieraMigliore(sport: Sport, club: String): List<String>

    @Query(
        "SELECT DISTINCT secondLogoPath FROM players WHERE sport = :sport AND secondLogoPath IS NOT NULL AND secondLogoPath != '' " +
            "AND LOWER(TRIM(secondLogoClub)) = LOWER(TRIM(:club))"
    )
    suspend fun findLogosBySecondLogoClub(sport: Sport, club: String): List<String>

    @Query("SELECT * FROM players WHERE sport = :sport AND anno = :anno")
    suspend fun findByAnno(sport: Sport, anno: Int): List<Player>

    // Giocatori senza stemma o con la foto al posto dello stemma (vedi PlayerRepository.fixClubLogos).
    @Query("UPDATE players SET logoPath = :logo WHERE id = :id")
    suspend fun setLogo(id: String, logo: String)

    // Tutte le coppie club/stemma salvate per lo sport: il confronto del nome del club si fa in
    // Kotlin (ClubNames.key), perché le fonti scrivono la stessa squadra in modi diversi.
    @Query(
        "SELECT carrieraMigliore AS club, logoPath AS logo FROM players WHERE sport = :sport " +
            "AND logoPath IS NOT NULL AND logoPath != '' AND carrieraMigliore != '' " +
            "UNION SELECT secondLogoClub AS club, secondLogoPath AS logo FROM players WHERE sport = :sport " +
            "AND secondLogoPath IS NOT NULL AND secondLogoPath != '' AND secondLogoClub != ''"
    )
    suspend fun findClubLogos(sport: Sport): List<ClubLogo>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(players: List<Player>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOne(player: Player)

    @Query("DELETE FROM players WHERE sport = :sport")
    suspend fun deleteAllBySport(sport: Sport)

    @Query("DELETE FROM players WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM players WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("SELECT COUNT(*) FROM players WHERE sport = :sport AND needsReview = 1")
    suspend fun countFlaggedForReview(sport: Sport): Int

    // Scadenza individuale: ogni giocatore torna in Revisione :intervalMillis dopo la SUA ultima
    // revisione (il controllo gira ogni giorno), al massimo :limit per volta.
    // Rotazione: entra per primo chi aspetta il turno da più tempo, contando sia l'ultima revisione
    // sia l'ultimo turno avuto (reviewTurnAt). Prima contava solo l'ultima revisione, che resta ferma
    // finché l'aggiornamento non viene accettato: chi non si trovava nelle fonti rientrava sempre per
    // primo e gli altri non arrivavano mai.
    @Query(
        "UPDATE players SET needsReview = 1, reviewTurnAt = :now WHERE id IN (" +
            "SELECT id FROM players WHERE sport = :sport AND stato IN (:stati) " +
            "AND needsReview = 0 AND (lastReviewedAt = 0 OR :now - lastReviewedAt >= :intervalMillis) " +
            "ORDER BY MAX(lastReviewedAt, reviewTurnAt) ASC, id ASC LIMIT :limit)"
    )
    suspend fun flagActiveForReview(
        sport: Sport,
        now: Long,
        intervalMillis: Long,
        limit: Int,
        stati: List<String> = PlayerStatus.inReview,
    ): Int

    /** Quanti giocatori scaduti aspettano ancora di entrare in Revisione. */
    @Query(
        "SELECT COUNT(*) FROM players WHERE sport = :sport AND stato IN (:stati) AND needsReview = 0 " +
            "AND (lastReviewedAt = 0 OR :now - lastReviewedAt >= :intervalMillis)"
    )
    suspend fun countWaitingForReview(sport: Sport, now: Long, intervalMillis: Long, stati: List<String> = PlayerStatus.inReview): Int

    /** Chi è in Revisione da prima di :before senza essere stato aggiornato cede il posto (al massimo
     *  :limit, i più vecchi) e va in fondo alla fila. */
    @Query(
        "UPDATE players SET needsReview = 0, reviewTurnAt = :now WHERE id IN (" +
            "SELECT id FROM players WHERE sport = :sport AND needsReview = 1 AND reviewTurnAt <= :before " +
            "ORDER BY reviewTurnAt ASC, id ASC LIMIT :limit)"
    )
    suspend fun yieldReviewTurns(sport: Sport, now: Long, before: Long, limit: Int): Int

    /** Turno usato senza aggiornamento (fonte non trovata o modifiche rifiutate): fuori dalla
     *  Revisione e in fondo alla fila, senza toccare la data dell'ultima revisione vera. */
    @Query("UPDATE players SET needsReview = 0, reviewTurnAt = :now WHERE id = :id")
    suspend fun releaseReviewTurn(id: String, now: Long)

    /** Chi ha già un nuovo stato (ritirato) non occupa più un posto in Revisione. */
    @Query("UPDATE players SET needsReview = 0 WHERE sport = :sport AND needsReview = 1 AND stato NOT IN (:stati)")
    suspend fun dropNotReviewable(sport: Sport, stati: List<String> = PlayerStatus.inReview)

    @Query("UPDATE players SET aspetto = :aspetto WHERE id = :id")
    suspend fun setAspetto(id: String, aspetto: String?)

    @Query("UPDATE players SET visionatoVideo = :value WHERE id = :id")
    suspend fun setVisionatoVideo(id: String, value: Boolean)

    // MotoGP/F1: logo della scuderia trovato dopo l'import (es. dalla schermata Miglior scuderia),
    // salvato su tutti i piloti di quella scuderia senza rileggerli da Wikipedia.
    @Query(
        "UPDATE players SET secondLogoClub = :team, secondLogoPath = :logo WHERE sport = :sport " +
            "AND LOWER(TRIM(carrieraMigliore)) = LOWER(TRIM(:team)) AND (secondLogoPath IS NULL OR secondLogoPath = '')"
    )
    suspend fun setTeamLogo(sport: Sport, team: String, logo: String)

    // MotoGP: scuderia (e logo) trovata dopo l'import per un pilota che non l'aveva.
    @Query("UPDATE players SET carrieraMigliore = :team, secondLogoClub = :team, secondLogoPath = :logo WHERE id = :id")
    suspend fun setRiderTeam(id: String, team: String, logo: String?)

    // Aprire la scheda di un giocatore lo segna come visionato (richiesto: solo all'apertura).
    @Query("UPDATE players SET visionato = 1 WHERE id = :id AND visionato = 0")
    suspend fun markVisionato(id: String)

    @Query("UPDATE players SET needsReview = 0, lastReviewedAt = :now WHERE id = :id")
    suspend fun clearReview(id: String, now: Long)
}

/** Uno stemma salvato e il club a cui appartiene (vedi [PlayerDao.findClubLogos]). */
data class ClubLogo(val club: String, val logo: String)
