// LifeHub AI — archivio locale Room: tutto resta sul telefono. © Roberto Di Flumeri
package com.lifehub.ai.dati

import android.content.Context
import androidx.room.*
import com.lifehub.ai.dominio.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ImpegniDao {
    @Query("SELECT * FROM impegni ORDER BY giorno, minuti") fun tutti(): Flow<List<Impegno>>
    @Query("SELECT * FROM impegni") suspend fun elenco(): List<Impegno>
    @Query("SELECT * FROM impegni WHERE id = :id") suspend fun trova(id: Long): Impegno?
    @Upsert suspend fun salva(i: Impegno): Long
    @Delete suspend fun elimina(i: Impegno)
}

@Dao
interface AttivitaDao {
    @Query("SELECT * FROM attivita ORDER BY completata, scadenza IS NULL, scadenza, id DESC") fun tutte(): Flow<List<Attivita>>
    @Query("SELECT * FROM attivita") suspend fun elenco(): List<Attivita>
    @Upsert suspend fun salva(a: Attivita): Long
    @Delete suspend fun elimina(a: Attivita)
}

@Dao
interface MovimentiDao {
    @Query("SELECT * FROM movimenti ORDER BY giorno DESC, id DESC") fun tutti(): Flow<List<Movimento>>
    @Query("SELECT * FROM movimenti") suspend fun elenco(): List<Movimento>
    @Upsert suspend fun salva(m: Movimento): Long
    @Delete suspend fun elimina(m: Movimento)
    @Query("SELECT * FROM budget") fun budget(): Flow<List<Budget>>
    @Query("SELECT * FROM budget") suspend fun elencoBudget(): List<Budget>
    @Upsert suspend fun salvaBudget(b: Budget)
    @Query("DELETE FROM budget WHERE categoria = :c") suspend fun eliminaBudget(c: CategoriaSpesa)
}

@Dao
interface DocumentiDao {
    @Query("SELECT * FROM documenti ORDER BY scadenza IS NULL, scadenza") fun tutti(): Flow<List<Documento>>
    @Query("SELECT * FROM documenti") suspend fun elenco(): List<Documento>
    @Upsert suspend fun salva(d: Documento): Long
    @Delete suspend fun elimina(d: Documento)
}

@Dao
interface SaluteDao {
    @Query("SELECT * FROM abitudini ORDER BY id") fun abitudini(): Flow<List<Abitudine>>
    @Query("SELECT * FROM abitudini") suspend fun elencoAbitudini(): List<Abitudine>
    @Upsert suspend fun salvaAbitudine(a: Abitudine): Long
    @Delete suspend fun eliminaAbitudine(a: Abitudine)
    @Query("DELETE FROM registro_abitudini WHERE abitudineId = :id") suspend fun eliminaRegistro(id: Long)
    @Query("SELECT * FROM registro_abitudini WHERE giorno >= :da") fun registro(da: Long): Flow<List<RegistroAbitudine>>
    @Query("SELECT * FROM registro_abitudini") suspend fun elencoRegistro(): List<RegistroAbitudine>
    @Upsert suspend fun registra(r: RegistroAbitudine)
    @Query("SELECT * FROM allenamenti ORDER BY giorno DESC, id DESC") fun allenamenti(): Flow<List<Allenamento>>
    @Query("SELECT * FROM allenamenti") suspend fun elencoAllenamenti(): List<Allenamento>
    @Upsert suspend fun salvaAllenamento(a: Allenamento): Long
    @Delete suspend fun eliminaAllenamento(a: Allenamento)
}

@Dao
interface ObiettiviDao {
    @Query("SELECT * FROM obiettivi ORDER BY id") fun tutti(): Flow<List<Obiettivo>>
    @Query("SELECT * FROM obiettivi") suspend fun elenco(): List<Obiettivo>
    @Upsert suspend fun salva(o: Obiettivo): Long
    @Delete suspend fun elimina(o: Obiettivo)
}

@Dao
interface MessaggiDao {
    @Query("SELECT * FROM messaggi ORDER BY id") fun tutti(): Flow<List<Messaggio>>
    @Insert suspend fun aggiungi(m: Messaggio): Long
    @Query("DELETE FROM messaggi") suspend fun svuota()
}

@Database(
    entities = [Impegno::class, Attivita::class, Movimento::class, Budget::class, Documento::class, Abitudine::class,
        RegistroAbitudine::class, Allenamento::class, Obiettivo::class, Messaggio::class],
    version = 1,
    exportSchema = false,
)
abstract class LifeHubDb : RoomDatabase() {
    abstract fun impegni(): ImpegniDao
    abstract fun attivita(): AttivitaDao
    abstract fun movimenti(): MovimentiDao
    abstract fun documenti(): DocumentiDao
    abstract fun salute(): SaluteDao
    abstract fun obiettivi(): ObiettiviDao
    abstract fun messaggi(): MessaggiDao

    companion object {
        @Volatile private var istanza: LifeHubDb? = null
        fun get(context: Context): LifeHubDb = istanza ?: synchronized(this) {
            istanza ?: Room.databaseBuilder(context.applicationContext, LifeHubDb::class.java, "lifehub.db").build().also { istanza = it }
        }
    }
}
