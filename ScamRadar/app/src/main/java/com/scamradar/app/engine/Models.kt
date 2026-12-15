// Copyright © Roberto Di Flumeri
package com.scamradar.app.engine

/** Il semaforo finale. */
enum class Verdict(val title: String, val subtitle: String) {
    SAFE("Sicuro", "Nessun segnale sospetto trovato"),
    CAUTION("Attenzione", "Alcuni elementi non sono chiari"),
    SCAM("Truffa probabile", "Non cliccare e non rispondere"),
}

/** Gravità di un segnale: decide il colore con cui viene mostrato. GOOD è un segnale rassicurante. */
enum class Severity { GOOD, INFO, LOW, MEDIUM, HIGH, CRITICAL }

/**
 * Un motivo del verdetto, scritto per chi non è esperto.
 * [points] pesa nel punteggio (vedi [Analyzer.verdictFor]); [decisive] porta da solo al rosso.
 */
data class Finding(
    val severity: Severity,
    val title: String,
    val detail: String,
    val points: Int = defaultPoints(severity),
    val decisive: Boolean = severity == Severity.CRITICAL,
) {
    companion object {
        fun defaultPoints(s: Severity) = when (s) {
            Severity.GOOD, Severity.INFO -> 0
            Severity.LOW -> 1
            Severity.MEDIUM -> 2
            Severity.HIGH -> 4
            Severity.CRITICAL -> 10
        }
    }
}

/** I tipi di truffa riconosciuti: servono a dare consigli mirati. */
enum class ScamType(val label: String) {
    PACCO("Finto pacco o corriere"),
    BANCA("Finta banca o Poste"),
    FAMILIARE("Finto parente"),
    INVESTIMENTO("Finto investimento"),
    LAVORO("Finta offerta di lavoro"),
    PREMIO("Finto premio o regalo"),
    ENTE("Finto ente pubblico o multa"),
    BOLLETTA("Finta bolletta o fornitore"),
    ACCOUNT("Finto blocco dell'account"),
    ANNUNCI("Truffa su siti di annunci"),
    ASSISTENZA("Finta assistenza tecnica"),
}

/** Il risultato del controllo di un link. */
data class LinkReport(
    val original: String,
    val host: String,
    val finalUrl: String? = null,
    val finalHost: String? = null,
    val ageDays: Long? = null,
    val listed: Boolean = false,
    val official: String? = null,
    val findings: List<Finding> = emptyList(),
    val onlineChecked: Boolean = false,
)

data class AdviceSection(val title: String, val items: List<String>)

data class Analysis(
    val text: String,
    val verdict: Verdict,
    val score: Int,
    val findings: List<Finding>,
    val types: Set<ScamType>,
    val links: List<LinkReport>,
    val advice: List<AdviceSection>,
)
