// Copyright © Roberto Di Flumeri
package com.scouttable.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// NB: incrementare questo numero ogni volta che cambiano i campi di Player — e aggiungere qui
// sotto la migrazione corrispondente (vedi MIGRATION_3_4/MIGRATION_4_5): senza una migrazione
// esplicita, fallbackToDestructiveMigration() cancella TUTTI i dati degli utenti già installati
// ad ogni aggiornamento che cambia lo schema (successo per errore due volte in questa sessione,
// aggiungendo "gol subiti" e poi le statistiche in Nazionale) — non accettabile per un semplice
// aggiornamento dell'app. fallbackToDestructiveMigration() resta solo come rete di sicurezza per
// salti di versione non altrimenti previsti (es. da un'installazione molto più vecchia).
private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN golSubiti INTEGER NOT NULL DEFAULT 0")
    }
}
private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN presenzeNazionale INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN punteggioNazionale INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN assistNazionale INTEGER NOT NULL DEFAULT 0")
    }
}
private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN rimbalzi INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN palleRecuperate INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN tiriDaDue INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN tiriDaTre INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN rimbalziNazionale INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN palleRecuperateNazionale INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN tackle INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN golEvitati INTEGER NOT NULL DEFAULT 0")
    }
}
private val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN golSubitiNazionale INTEGER NOT NULL DEFAULT 0")
    }
}
private val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN percentualeTiriDaDue INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN percentualeTiriDaTre INTEGER NOT NULL DEFAULT 0")
    }
}
private val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN lastReviewedAt INTEGER NOT NULL DEFAULT 0")
    }
}
private val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN secondLogoClub TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE players ADD COLUMN secondLogoPath TEXT")
        db.execSQL("ALTER TABLE players ADD COLUMN secondLogoPeriodo TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE players ADD COLUMN secondLogoPresenze INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN secondLogoGol INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN giovanili TEXT")
        db.execSQL("ALTER TABLE players ADD COLUMN secondLogoEff INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN effMedio INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN minutiCarriera INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN minutiNazionale INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN college TEXT NOT NULL DEFAULT ''")
    }
}
private val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN visionato INTEGER NOT NULL DEFAULT 0")
    }
}
private val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN star INTEGER NOT NULL DEFAULT 0")
    }
}
// Nessuna colonna nuova: converte gli stati già salvati. "Svincolato" vale sempre "Attivo", e gli
// stati vuoti erano giocatori trovati solo su Wikipedia/Proballers (bug: lo stato non veniva mai
// impostato), in pratica tutti in attività.
private val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE players SET stato = 'Attivo' WHERE stato = 'Svincolato' OR TRIM(stato) = ''")
    }
}
// Nessuna colonna nuova: toglie gli asterischi rimasti nel college da un vecchio bug (più
// college elencati a punti su Wikipedia, es. "* Antelope Valley").
private val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE players SET college = TRIM(REPLACE(college, '*', '')) WHERE college LIKE '%*%'")
    }
}
private val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN scouting INTEGER NOT NULL DEFAULT 0")
    }
}
// Nessuna colonna nuova: la lotta olimpica (Sport.LOTTA) non esiste più, i suoi atleti vanno tolti
// altrimenti SportConverter fallirebbe leggendo "LOTTA" (Sport.valueOf).
private val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DELETE FROM players WHERE sport = 'LOTTA'")
    }
}

// Colonna "femminile" per tutti gli sport (le lotte continuano a usare ruolo = "Femminile") e
// stelle ricalcolate con le nuove regole di lotte (% vittorie e % KO) e motori (gare vinte × 2).
private val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN femminile INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE players SET femminile = 1 WHERE ruolo = 'Femminile' AND sport IN ('PUGILATO','MMA','KICKBOXING','SUMO','WRESTLING')")
        // Lotte: presenze = incontri, punteggio = vinti, rimbalzi = vinti per KO.
        db.execSQL(
            "UPDATE players SET star = CASE WHEN presenze > 0 AND punteggio > 0 " +
                "AND punteggio * 100 >= presenze * 80 AND rimbalzi * 100 >= punteggio * 80 THEN 1 ELSE 0 END " +
                "WHERE sport IN ('PUGILATO','MMA','KICKBOXING','SUMO','WRESTLING')",
        )
        // MotoGP / F1: presenze = gare, rimbalzi = gare vinte.
        db.execSQL("UPDATE players SET star = CASE WHEN presenze > 0 AND rimbalzi * 2 > presenze THEN 1 ELSE 0 END WHERE sport IN ('MOTOGP','FORMULA1')")
    }
}

// Schede degli allenatori (calcio e basket): tabella nuova, i giocatori non cambiano.
private val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS coaches (id TEXT NOT NULL, sport TEXT NOT NULL, nome TEXT NOT NULL, " +
                "anno INTEGER NOT NULL, nazione TEXT NOT NULL, squadra TEXT NOT NULL, fotoUrl TEXT, " +
                "partite INTEGER NOT NULL, vinte INTEGER NOT NULL, pareggiate INTEGER NOT NULL, perse INTEGER NOT NULL, " +
                "dettaglio TEXT NOT NULL, sourceUrl TEXT NOT NULL, updatedAt INTEGER NOT NULL, PRIMARY KEY(id))",
        )
    }
}

// "Visionato in video", turno di revisione (rotazione) e aspetto dell'avatar 3D scelto a mano.
private val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE players ADD COLUMN visionatoVideo INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN reviewTurnAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE players ADD COLUMN aspetto TEXT")
    }
}

@Database(entities = [Player::class, com.scouttable.app.data.coach.Coach::class], version = 19, exportSchema = false)
@TypeConverters(SportConverter::class)
abstract class ScoutTableDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
    abstract fun coachDao(): com.scouttable.app.data.coach.CoachDao

    companion object {
        const val DB_NAME = "scouttable.db"

        @Volatile
        private var instance: ScoutTableDatabase? = null

        fun get(context: Context): ScoutTableDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ScoutTableDatabase::class.java,
                    DB_NAME,
                ).addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19)
                    .fallbackToDestructiveMigration()
                    // L'app gestisce solo Basket, Calcio e Basket regionale: i dati di altri sport
                    // (versioni precedenti o backup importati) vengono rimossi all'apertura.
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            db.execSQL("DELETE FROM players WHERE sport NOT IN (${Sport.SQL_IN})")
                            db.execSQL("DELETE FROM coaches WHERE sport NOT IN (${Sport.SQL_IN})")
                        }
                    })
                    .build().also { instance = it }
            }

        /**
         * Chiude la connessione corrente e scarta l'istanza: necessario prima di leggere/sovrascrivere
         * il file del database da fuori Room (export/import backup), altrimenti una connessione
         * già aperta continuerebbe a usare pagine/cache riferite al file precedente.
         */
        fun closeAndReset() = synchronized(this) {
            instance?.close()
            instance = null
        }
    }
}
