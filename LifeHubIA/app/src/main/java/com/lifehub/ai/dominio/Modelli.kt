// LifeHub AI — modelli dei dati (entità Room). Le date sono giorni (LocalDate.toEpochDay), gli orari minuti dalla mezzanotte. © Roberto Di Flumeri
package com.lifehub.ai.dominio

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import com.lifehub.ai.i18n.tr

enum class CategoriaImpegno(private val etichettaF: () -> String) {
    LAVORO({ tr("Work", "Lavoro") }), PERSONALE({ tr("Personal", "Personale") }), SALUTE({ tr("Health", "Salute") }), FAMIGLIA({ tr("Family", "Famiglia") }), STUDIO({ tr("Study", "Studio") }), ALTRO({ tr("Other", "Altro") })
    ;
    val etichetta: String get() = etichettaF()
}

enum class Ricorrenza(private val etichettaF: () -> String) {
    NESSUNA({ tr("Never", "Mai") }), GIORNALIERA({ tr("Every day", "Ogni giorno") }), SETTIMANALE({ tr("Every week", "Ogni settimana") }), MENSILE({ tr("Every month", "Ogni mese") }), ANNUALE({ tr("Every year", "Ogni anno") })
    ;
    val etichetta: String get() = etichettaF()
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

enum class Priorita(private val etichettaF: () -> String, val peso: Int) { BASSA({ tr("Low", "Bassa") }, 1), MEDIA({ tr("Medium", "Media") }, 2), ALTA({ tr("High", "Alta") }, 3)
    ;
    val etichetta: String get() = etichettaF()
}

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

enum class CategoriaSpesa(private val etichettaF: () -> String, val essenziale: Boolean) {
    CASA({ tr("Home", "Casa") }, true), SPESA({ tr("Groceries", "Spesa alimentare") }, true), BOLLETTE({ tr("Bills", "Bollette") }, true), TRASPORTI({ tr("Transport", "Trasporti") }, true),
    SALUTE({ tr("Health", "Salute") }, true), ABBONAMENTI({ tr("Subscriptions", "Abbonamenti") }, false), RISTORANTI({ tr("Restaurants and bars", "Ristoranti e bar") }, false),
    SVAGO({ tr("Leisure", "Svago") }, false), SHOPPING({ tr("Shopping", "Shopping") }, false), ISTRUZIONE({ tr("Education", "Istruzione") }, true), ALTRO({ tr("Other", "Altro") }, false),
    STIPENDIO({ tr("Salary", "Stipendio") }, true), ENTRATE_EXTRA({ tr("Other income", "Altre entrate") }, true)
    ;
    val etichetta: String get() = etichettaF()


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

enum class TipoDocumento(private val etichettaF: () -> String, val preavvisoTipico: Int) {
    CIE({ tr("ID card", "Carta d'identità") }, 60), PATENTE({ tr("Driving licence", "Patente") }, 60), PASSAPORTO({ tr("Passport", "Passaporto") }, 90), SPID({ "SPID" }, 30),
    TESSERA_SANITARIA({ tr("Health card", "Tessera sanitaria") }, 30), BOLLETTA({ tr("Bill", "Bolletta") }, 7), ASSICURAZIONE({ tr("Insurance", "Assicurazione") }, 30),
    REVISIONE({ tr("Car inspection", "Revisione auto") }, 30), BOLLO({ tr("Car tax", "Bollo auto") }, 15), CONTRATTO({ tr("Contract", "Contratto") }, 30), ALTRO({ tr("Other", "Altro") }, 15)
    ;
    val etichetta: String get() = etichettaF()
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

enum class TipoAbitudine(private val etichettaF: () -> String, private val unitaF: () -> String, val obiettivoTipico: Int) {
    ACQUA({ tr("Drink water", "Bere acqua") }, { tr("glasses", "bicchieri") }, 8), PASSI({ tr("Steps", "Passi") }, { tr("steps", "passi") }, 8000), SONNO({ tr("Sleep", "Sonno") }, { tr("hours", "ore") }, 8),
    MEDITAZIONE({ tr("Meditation", "Meditazione") }, { tr("minutes", "minuti") }, 10), LETTURA({ tr("Reading", "Lettura") }, { tr("pages", "pagine") }, 20), FRUTTA({ tr("Fruit and veg", "Frutta e verdura") }, { tr("portions", "porzioni") }, 5),
    PERSONALIZZATA({ tr("Habit", "Abitudine") }, { tr("times", "volte") }, 1)
    ;
    val etichetta: String get() = etichettaF()
    val unita: String get() = unitaF()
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

enum class TipoAllenamento(private val etichettaF: () -> String, val kcalMinuto: Int) {
    CAMMINATA({ tr("Walk", "Camminata") }, 4), CORSA({ tr("Run", "Corsa") }, 10), PALESTRA({ tr("Gym", "Palestra") }, 7), BICI({ tr("Bike", "Bici") }, 8), NUOTO({ tr("Swimming", "Nuoto") }, 9), YOGA({ "Yoga" }, 3), ALTRO({ tr("Other", "Altro") }, 5)
    ;
    val etichetta: String get() = etichettaF()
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

enum class AreaObiettivo(private val etichettaF: () -> String) { FINANZE({ tr("Finances", "Finanze") }), SALUTE({ tr("Health", "Salute") }), CARRIERA({ tr("Career", "Carriera") }), STUDIO({ tr("Study", "Studio") }), PERSONALE({ tr("Personal", "Personale") })
    ;
    val etichetta: String get() = etichettaF()
}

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
