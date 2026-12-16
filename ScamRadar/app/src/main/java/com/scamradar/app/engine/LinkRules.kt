// Copyright © Roberto Di Flumeri
package com.scamradar.app.engine

import com.scamradar.app.i18n.tr

/** Controlli di un link fatti sul telefono, senza aprire il sito. */
object LinkRules {

    val shorteners = setOf(
        "bit.ly", "tinyurl.com", "t.ly", "is.gd", "cutt.ly", "rebrand.ly", "ow.ly", "shorturl.at", "rb.gy",
        "tiny.cc", "s.id", "goo.su", "qrco.de", "bl.ink", "short.io", "shorturl.gg", "v.gd", "lnkd.in",
        "t.co", "buff.ly", "tiny.one", "urlz.fr", "shorter.me", "u.to", "clck.ru", "did.li", "1url.com",
    )

    /** Piattaforme dove chiunque crea un sito gratis in pochi minuti: comode, ma molto usate dai truffatori. */
    val freeHosting = setOf(
        "pages.dev", "workers.dev", "vercel.app", "netlify.app", "web.app", "firebaseapp.com", "github.io",
        "blogspot.com", "weebly.com", "wixsite.com", "glitch.me", "herokuapp.com", "ngrok.io", "ngrok-free.app",
        "square.site", "godaddysites.com", "webflow.io", "r2.dev", "onrender.com", "repl.co", "000webhostapp.com",
        "framer.website", "mystrikingly.com", "jimdosite.com", "amazonaws.com", "azurewebsites.net",
        "web.core.windows.net", "appspot.com", "surge.sh", "fly.dev", "glide.page", "carrd.co", "duckdns.org",
        "teachable.com", "ipfs.io", "dweb.link", "cloudflare-ipfs.com", "translate.goog", "sites.google.com",
    )

    private val riskyTlds = setOf(
        "xyz", "top", "icu", "click", "cfd", "sbs", "buzz", "rest", "cyou", "bond", "vip", "lol", "quest",
        "cam", "monster", "tk", "ml", "ga", "cf", "gq", "zip", "mov", "support", "help", "live", "online",
        "site", "shop", "store", "fun", "life", "world", "today", "work", "loan", "win", "bid",
    )

    private val bait = listOf(
        "verifica", "verify", "sicurezza", "secure", "security", "login", "accesso", "account", "update",
        "aggiorna", "conferma", "confirm", "rimborso", "refund", "tracking", "track", "consegna", "delivery",
        "pacco", "sblocco", "unlock", "assistenza", "support", "pagamento", "payment", "premio", "bonus",
        "multa", "pedaggio", "giacenza", "spedizione", "auth", "wallet", "recupero",
    )

    /** La piattaforma gratuita su cui è il sito, null se non è una di queste. */
    fun hostingOf(host: String): String? =
        freeHosting.firstOrNull { host == it || host.endsWith(".$it") }

    fun isShortener(host: String): Boolean = host.removePrefix("www.") in shorteners

    /** I segnali di rischio del link; [official] è il brand se il link porta a un suo sito ufficiale. */
    fun check(link: ParsedLink): Pair<List<Finding>, Brand?> {
        val out = mutableListOf<Finding>()
        val host = link.host
        val reg = link.registrable
        val official = Brands.officialOf(reg)
        val hosting = hostingOf(host)

        if (Links.isIp(host)) {
            out += Finding(Severity.HIGH, tr("The link is a numeric address", "Il link è un indirizzo numerico"),
                tr("The link has no name ($host). Legitimate companies always use their own name, never just numbers.", "Il link non ha un nome ($host). Le aziende serie usano sempre il proprio nome, mai solo numeri."))
        }
        if (host.split('.').any { it.startsWith("xn--") }) {
            out += Finding(Severity.CRITICAL, tr("The site name uses deceptive letters", "Il nome del sito usa lettere ingannevoli"),
                tr("The name contains characters from other alphabets that look like ours: it's a trick to imitate a real site.", "Il nome contiene caratteri di altri alfabeti che sembrano uguali ai nostri: è un trucco per imitare un sito vero."))
        }
        if (link.hasUserInfo) {
            out += Finding(Severity.HIGH, tr("The link hides the real address", "Il link nasconde il vero indirizzo"),
                tr("There's an @ in the address: everything before it is ignored and the real site is $host.", "C'è una @ nell'indirizzo: tutto quello che sta prima viene ignorato e il sito vero è $host."))
        }
        if (isShortener(host)) {
            out += Finding(Severity.MEDIUM, tr("Shortened link", "Link accorciato"),
                tr("$host hides the real site behind a short address. Banks and public bodies don't use them in messages.", "$host nasconde il sito vero dietro un indirizzo corto. Le banche e gli enti non li usano nei messaggi."))
        }

        if (official != null) {
            out += Finding(Severity.GOOD, tr("Leads to the official site of ${official.name}", "Porta al sito ufficiale di ${official.name}"),
                tr("The domain $reg is the official one. Still check that the message doesn't ask you for codes or payments.", "Il dominio $reg è quello ufficiale. Controlla comunque che il messaggio non ti chieda codici o pagamenti."))
            return out to official
        }

        // Il brand nominato nel nome del sito: per i siti su piattaforme gratuite conta solo la parte scelta dal truffatore.
        val ownPart = if (hosting != null) host.removeSuffix(hosting).trimEnd('.') else host
        val mentioned = if (ownPart.isNotEmpty()) Brands.mentionedIn(ownPart) else null
        val typo = if (hosting == null) Brands.typosquatOf(reg) else null
        when {
            mentioned != null -> out += Finding(Severity.CRITICAL, tr("Pretends to be ${mentioned.name}", "Finge di essere ${mentioned.name}"),
                tr("The site $host uses the name ${mentioned.name}, but it isn't one of its official addresses ", "Il sito $host usa il nome ${mentioned.name}, ma non è un suo indirizzo ufficiale ") +
                    tr("(${mentioned.domains.first()}). It's the typical phishing trick.", "(${mentioned.domains.first()}). È il trucco tipico del phishing."))
            typo != null -> out += Finding(Severity.CRITICAL, tr("Imitates the site of ${typo.name}", "Imita il sito di ${typo.name}"),
                tr("$reg is almost the same as ${typo.domains.first()} but has one different letter: it's made to fool you at a glance.", "$reg è quasi uguale a ${typo.domains.first()} ma ha una lettera diversa: è fatto per ingannare a colpo d'occhio."))
        }

        if (hosting != null) {
            out += Finding(Severity.MEDIUM, tr("Site created on a free platform", "Sito creato su una piattaforma gratuita"),
                tr("The site is hosted on $hosting, where anyone can create one in minutes without being identified.", "Il sito è ospitato su $hosting, dove chiunque può crearne uno in pochi minuti senza farsi identificare."))
        }
        val tld = host.substringAfterLast('.')
        if (tld in riskyTlds) {
            out += Finding(Severity.MEDIUM, tr("Unreliable site extension", "Estensione del sito poco affidabile"),
                tr("Sites ending in .$tld cost very little and are widely used for scams.", "I siti che finiscono in .$tld costano pochissimo e sono molto usati per truffe."))
        }
        val baitWord = bait.firstOrNull { host.contains(it) }
        if (baitWord != null && !isShortener(host)) {
            out += Finding(Severity.MEDIUM, tr("Site name designed to reassure", "Nome del sito pensato per rassicurare"),
                tr("The name contains \"$baitWord\": scammers add words like 'verify', 'security' or 'delivery' to look official.", "Il nome contiene \"$baitWord\": i truffatori aggiungono parole come verifica, sicurezza o consegna per sembrare ufficiali."))
        }
        val label = reg.substringBefore('.')
        if (label.count { it == '-' } >= 2 || (label.count { it.isDigit() } >= 3 && label.any { it.isLetter() })) {
            out += Finding(Severity.LOW, tr("Confusing site name", "Nome del sito confuso"),
                tr("$reg has many hyphens or numbers: real companies' sites have simple names.", "$reg ha molti trattini o numeri: i siti delle aziende vere hanno nomi semplici."))
        }
        if (host.split('.').size >= 5) {
            out += Finding(Severity.LOW, tr("Very long address", "Indirizzo molto lungo"),
                tr("The site name has many parts: it's often used to show a well-known name at the start and hide the real one at the end.", "Il nome del sito ha molte parti: serve spesso a far leggere un nome noto all'inizio e nascondere quello vero alla fine."))
        }
        if (link.scheme == "http" && link.original.startsWith("http://", ignoreCase = true)) {
            out += Finding(Severity.LOW, tr("Unprotected connection", "Collegamento non protetto"),
                tr("The link uses http, not https: the data you enter travels unprotected.", "Il link usa http e non https: i dati che inserisci viaggiano senza protezione."))
        }
        return out to null
    }
}
