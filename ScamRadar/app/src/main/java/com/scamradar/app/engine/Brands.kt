// Copyright © Roberto Di Flumeri
package com.scamradar.app.engine

/**
 * Aziende ed enti che i truffatori imitano più spesso in Italia, con i loro domini ufficiali.
 * [keys] sono le parole cercate nel nome del sito: se un sito contiene "poste" ma non è un dominio
 * ufficiale di Poste, finge di esserlo.
 */
data class Brand(val name: String, val keys: List<String>, val domains: List<String>)

object Brands {
    val all = listOf(
        Brand("Poste Italiane", listOf("poste", "postepay", "bancoposta"), listOf("poste.it", "posteitaliane.it", "postepay.it")),
        Brand("Intesa Sanpaolo", listOf("intesa", "sanpaolo"), listOf("intesasanpaolo.com", "intesasanpaolo.it")),
        Brand("UniCredit", listOf("unicredit"), listOf("unicredit.it", "unicredit.eu", "unicreditgroup.eu")),
        Brand("BPER Banca", listOf("bper"), listOf("bper.it")),
        Brand("Banco BPM", listOf("bancobpm"), listOf("bancobpm.it", "webank.it")),
        Brand("Monte dei Paschi", listOf("montepaschi", "mps"), listOf("mps.it")),
        Brand("BNL", listOf("bnl"), listOf("bnl.it")),
        Brand("Fineco", listOf("fineco"), listOf("finecobank.com", "fineco.it")),
        Brand("Credem", listOf("credem"), listOf("credem.it")),
        Brand("Mediolanum", listOf("mediolanum"), listOf("bancamediolanum.it", "mediolanum.it")),
        Brand("Nexi", listOf("nexi"), listOf("nexi.it", "nexigroup.com")),
        Brand("PayPal", listOf("paypal"), listOf("paypal.com", "paypal.it", "paypal.me")),
        Brand("Amazon", listOf("amazon", "amzn"), listOf("amazon.it", "amazon.com", "amazon.de", "amazon.fr", "amazon.es", "amzn.to", "amzn.eu")),
        Brand("Agenzia delle Entrate", listOf("agenziaentrate", "agenzia-entrate", "entrate"), listOf("agenziaentrate.gov.it", "agenziaentrateriscossione.gov.it")),
        Brand("INPS", listOf("inps"), listOf("inps.it")),
        Brand("BRT", listOf("brt", "bartolini"), listOf("brt.it")),
        Brand("GLS", listOf("gls"), listOf("gls-italy.com", "gls-group.eu", "gls-group.com")),
        Brand("DHL", listOf("dhl"), listOf("dhl.com", "dhl.it", "dhl.de")),
        Brand("UPS", listOf("ups"), listOf("ups.com")),
        Brand("SDA", listOf("sda"), listOf("sda.it")),
        Brand("Telepass", listOf("telepass"), listOf("telepass.com", "telepass.it")),
        Brand("Autostrade per l'Italia", listOf("autostrade"), listOf("autostrade.it")),
        Brand("Enel", listOf("enel"), listOf("enel.it", "enel.com")),
        Brand("Netflix", listOf("netflix"), listOf("netflix.com")),
        Brand("Apple", listOf("apple", "icloud"), listOf("apple.com", "icloud.com")),
        Brand("Microsoft", listOf("microsoft", "outlook", "office365"), listOf("microsoft.com", "live.com", "outlook.com", "office.com")),
        Brand("Google", listOf("google", "gmail"), listOf("google.com", "google.it", "gmail.com", "youtube.com")),
        Brand("WhatsApp", listOf("whatsapp"), listOf("whatsapp.com", "wa.me")),
        Brand("Instagram", listOf("instagram"), listOf("instagram.com")),
        Brand("Facebook", listOf("facebook"), listOf("facebook.com", "fb.com", "fb.me")),
        Brand("Vinted", listOf("vinted"), listOf("vinted.it", "vinted.com")),
        Brand("Subito", listOf("subito"), listOf("subito.it")),
        Brand("SPID", listOf("spid"), listOf("spid.gov.it", "agid.gov.it")),
        Brand("TIM", listOf("tim"), listOf("tim.it", "telecomitalia.it")),
        Brand("Vodafone", listOf("vodafone"), listOf("vodafone.it", "vodafone.com")),
        Brand("WindTre", listOf("windtre"), listOf("windtre.it")),
        Brand("Iliad", listOf("iliad"), listOf("iliad.it")),
    )

    /** Brand ufficiale di un dominio registrabile, null se non è un dominio ufficiale noto. */
    fun officialOf(registrable: String): Brand? = all.firstOrNull { b -> b.domains.any { it == registrable } }

    /** Brand nominato nel nome dell'host (parola intera tra punti o trattini, o sottostringa lunga). */
    fun mentionedIn(host: String): Brand? {
        val parts = host.lowercase().split('.', '-')
        return all.firstOrNull { b ->
            b.keys.any { k -> parts.any { it == k } || (k.length >= 5 && host.contains(k)) }
        }
    }

    /** Brand imitato con una lettera cambiata (es. "paypa1", "postte"), null se nessuno. */
    fun typosquatOf(registrable: String): Brand? {
        val label = registrable.substringBefore('.')
        if (label.length < 5) return null
        for (b in all) for (d in b.domains) {
            val official = d.substringBefore('.')
            if (official.length < 5 || official == label) continue
            val limit = if (official.length >= 9) 2 else 1
            if (levenshtein(label, official, limit) in 1..limit) return b
        }
        return null
    }

    internal fun levenshtein(a: String, b: String, limit: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > limit) return limit + 1
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            var best = cur[0]
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
                best = minOf(best, cur[j])
            }
            if (best > limit) return limit + 1
            prev = cur
        }
        return prev[b.length]
    }
}
