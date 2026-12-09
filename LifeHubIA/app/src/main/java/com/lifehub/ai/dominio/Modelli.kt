// LifeHub AI — modelli dei dati (entità Room). Le date sono giorni (LocalDate.toEpochDay), gli orari minuti dalla mezzanotte. © Roberto Di Flumeri
package com.lifehub.ai.dominio

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

enum class CategoriaImpegno(val etichetta: String) {
    LAVORO("Lavoro"), PERSONALE("Personale"), SALUTE("Salute"), FAMIGLIA("Famiglia"), STUDIO("Studio"), ALTRO("Altro")
}

enum class Ricorrenza(val etichetta: String) {
    NESSUNA("Mai"), GIORNALIERA("Ogni giorno"), SETTIMANALE("Ogni settimana"), MENSILE("Ogni mese"), ANNUALE("Ogni anno")
}

/** Impegno in agenda: riunione, appuntamento, promemoria. minuti = null → tutto il giorno. */
@Entity(tableName = "impegni")
data class Impegno(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titolo: String,
    val giorno: Long,
    val minuti: Int? = null,
    val durataMinuti: Int = 60,
    val categoria: CategoriaImpegno = CategoriaImpegno.PERSONALE,
    val luogo: String? = null,
    val note: String? = null,
    /** Minuti di anticipo per la notifica; null = nessun promemoria. */
    val promemoria: Int? = 15,
    val ricorrenza: Ricorrenza = Ricorrenza.NESSUNA,
    /** Per gli impegni ricorrenti vale per la singola occorrenza di "giornoCompletato". */
    val completato: Boolean = false,
    val giornoCompletato: Long? = null,
) {
    val data: LocalDate get() = LocalDate.ofEpochDay(giorno)
    fun completatoIl(g: Long) = completato && (ricorrenza == Ricorrenza.NESSUNA || giornoCompletato == g)
}

enum class Priorita(val etichetta: String, val peso: Int) { BASSA("Bassa", 1), MEDIA("Media", 2), ALTA("Alta", 3) }

/** Attività (to-do) con progetto facoltativo. */
@Entity(tableName = "attivita")
data class Attivita(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titolo: String,
    val progetto: String? = null,
    val priorita: Priorita = Priorita.MEDIA,
    val scadenza: Long? = null,
    val completata: Boolean = false,
    val completataIl: Long? = null,
    val note: String? = null,
    val creataIl: Long = LocalDate.now().toEpochDay(),
)

enum class TipoMovimento { ENTRATA, USCITA }

enum class CategoriaSpesa(val etichetta: String, val essenziale: Boolean) {
    CASA("Casa", true), SPESA("Spesa alimentare", true), BOLLETTE("Bollette", true), TRASPORTI("Trasporti", true),
    SALUTE("Salute", true), ABBONAMENTI("Abbonamenti", false), RISTORANTI("Ristoranti e bar", false),
    SVAGO("Svago", false), SHOPPING("Shopping", false), ISTRUZIONE("Istruzione", true), ALTRO("Altro", false),
    STIPENDIO("Stipendio", true), ENTRATE_EXTRA("Altre entrate", true);

    companion object {
        val uscite = entries.filter { it != STIPENDIO && it != ENTRATE_EXTRA }
        val entrate = listOf(STIPENDIO, ENTRATE_EXTRA, ALTRO)
    }
}

/** Entrata o uscita. Importo in centesimi per evitare arrotondamenti. ricorrente = si ripete ogni mese. */
@Entity(tableName = "movimenti")
data class Movimento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipo: TipoMovimento,
    val importoCent: Long,
    val categoria: CategoriaSpesa,
    val descrizione: String,
    val giorno: Long,
    val ricorrente: Boolean = false,
)

/** Budget mensile per categoria di spesa. */
@Entity(tableName = "budget")
data class Budget(
    @PrimaryKey val categoria: CategoriaSpesa,
    val limiteCent: Long,
)

enum class TipoDocumento(val etichetta: String, val preavvisoTipico: Int) {
    CIE("Carta d'identità", 60), PATENTE("Patente", 60), PASSAPORTO("Passaporto", 90), SPID("SPID", 30),
    TESSERA_SANITARIA("Tessera sanitaria", 30), BOLLETTA("Bolletta", 7), ASSICURAZIONE("Assicurazione", 30),
    REVISIONE("Revisione auto", 30), BOLLO("Bollo auto", 15), CONTRATTO("Contratto", 30), ALTRO("Altro", 15)
}

/** Documento importante con scadenza e giorni di preavviso. */
@Entity(tableName = "documenti")
data class Documento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val tipo: TipoDocumento,
    val scadenza: Long? = null,
    val preavvisoGiorni: Int = tipo.preavvisoTipico,
    val numero: String? = null,
    val importoCent: Long? = null,
    val note: String? = null,
)

enum class TipoAbitudine(val etichetta: String, val unita: String, val obiettivoTipico: Int) {
    ACQUA("Bere acqua", "bicchieri", 8), PASSI("Passi", "passi", 8000), SONNO("Sonno", "ore", 8),
    MEDITAZIONE("Meditazione", "minuti", 10), LETTURA("Lettura", "pagine", 20), FRUTTA("Frutta e verdura", "porzioni", 5),
    PERSONALIZZATA("Abitudine", "volte", 1)
}

/** Abitudine quotidiana con obiettivo (es. 8 bicchieri d'acqua). */
@Entity(tableName = "abitudini")
data class Abitudine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val tipo: TipoAbitudine,
    val obiettivo: Int,
    val unita: String = tipo.unita,
)

/** Valore registrato per un'abitudine in un giorno. */
@Entity(tableName = "registro_abitudini", primaryKeys = ["abitudineId", "giorno"])
data class RegistroAbitudine(val abitudineId: Long, val giorno: Long, val valore: Int)

enum class TipoAllenamento(val etichetta: String, val kcalMinuto: Int) {
    CAMMINATA("Camminata", 4), CORSA("Corsa", 10), PALESTRA("Palestra", 7), BICI("Bici", 8), NUOTO("Nuoto", 9), YOGA("Yoga", 3), ALTRO("Altro", 5)
}

@Entity(tableName = "allenamenti")
data class Allenamento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipo: TipoAllenamento,
    val minuti: Int,
    val giorno: Long,
    val note: String? = null,
) {
    val kcal get() = minuti * tipo.kcalMinuto
}

enum class AreaObiettivo(val etichetta: String) { FINANZE("Finanze"), SALUTE("Salute"), CARRIERA("Carriera"), STUDIO("Studio"), PERSONALE("Personale") }

/** Obiettivo misurabile (es. risparmiare 1.000 €, correre 100 km). */
@Entity(tableName = "obiettivi")
data class Obiettivo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titolo: String,
    val area: AreaObiettivo,
    val traguardo: Double,
    val attuale: Double = 0.0,
    val unita: String = "",
    val scadenza: Long? = null,
) {
    val percentuale: Int get() = if (traguardo <= 0) 0 else ((attuale / traguardo) * 100).toInt().coerceIn(0, 100)
    val raggiunto get() = traguardo > 0 && attuale >= traguardo
}

/** Messaggio della chat con l'assistente. */
@Entity(tableName = "messaggi")
data class Messaggio(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dallUtente: Boolean,
    val testo: String,
    val ora: Long = System.currentTimeMillis(),
)
