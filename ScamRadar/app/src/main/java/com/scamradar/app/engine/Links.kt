// Copyright © Roberto Di Flumeri
package com.scamradar.app.engine

import java.net.IDN

/** Un link trovato nel testo, già scomposto. */
data class ParsedLink(
    val original: String,
    val url: String,
    val scheme: String,
    val host: String,
    val registrable: String,
    val hasUserInfo: Boolean,
    val path: String,
)

object Links {

    /** TLD accettati per i domini scritti senza http:// o www. (es. "poste-verifica.com/login"). */
    private val bareTlds = setOf(
        "com", "it", "net", "org", "info", "eu", "biz", "io", "co", "me", "app", "dev", "xyz", "top", "online",
        "site", "shop", "store", "live", "club", "icu", "click", "link", "vip", "cfd", "sbs", "buzz", "rest",
        "help", "support", "cc", "ws", "tk", "ml", "ga", "cf", "gq", "ly", "gd", "to", "at", "de", "fr", "es",
        "uk", "us", "ru", "cn", "in", "pro", "tech", "cyou", "bond", "lol", "quest", "cam", "monster", "fun",
        "zip", "mov", "page", "website", "space", "life", "world", "today", "news", "email", "services",
    )

    // Le seconde parti di dominio dove il nome registrabile ha tre etichette (es. "agenziaentrate.gov.it").
    private val secondLevel = setOf(
        "gov.it", "edu.it", "co.uk", "org.uk", "gov.uk", "ac.uk", "com.br", "com.au", "co.jp", "co.in",
        "com.ar", "com.mx", "com.tr", "com.cn", "co.za", "com.es", "com.pl", "com.ru",
    )

    private val schemeRegex = Regex("""(?i)\b(?:https?://|www\.)[^\s<>"'«»]+""")
    private val bareRegex = Regex("""(?i)(?<![@\w.-])((?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+([a-z]{2,24}))(/[^\s<>"'«»]*)?""")

    /** Tutti i link del testo, senza doppioni, nell'ordine in cui compaiono. */
    fun extract(text: String): List<ParsedLink> {
        val found = linkedMapOf<String, ParsedLink>()
        val taken = mutableListOf<IntRange>()
        for (m in schemeRegex.findAll(text)) {
            taken += m.range
            parse(m.value)?.let { found.putIfAbsent(it.url, it) }
        }
        for (m in bareRegex.findAll(text)) {
            if (taken.any { m.range.first in it }) continue
            val tld = m.groupValues[2].lowercase()
            if (tld !in bareTlds) continue
            // Evita due frasi attaccate dal punto ("ciao.Me lo dici"): un TLD con maiuscole senza path non è un link.
            if (m.groupValues[2].any { it.isUpperCase() } && m.groupValues[3].isEmpty()) continue
            parse(m.value)?.let { found.putIfAbsent(it.url, it) }
        }
        return found.values.toList()
    }

    /** Scompone un link; null se non è un indirizzo web valido. */
    fun parse(raw: String): ParsedLink? {
        val cleaned = raw.trim().trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '>', '"', '\'', '»')
        if (cleaned.isEmpty()) return null
        val withScheme = if (cleaned.contains("://")) cleaned else "http://$cleaned"
        val scheme = withScheme.substringBefore("://").lowercase()
        if (scheme != "http" && scheme != "https") return null
        val rest = withScheme.substringAfter("://")
        val authority = rest.takeWhile { it != '/' && it != '?' && it != '#' }
        val path = rest.substring(authority.length)
        val hasUserInfo = authority.contains('@')
        var hostPart = authority.substringAfterLast('@')
        hostPart = if (hostPart.startsWith("[")) hostPart.substringBefore(']') + "]" else hostPart.substringBefore(':')
        if (hostPart.isEmpty()) return null
        val host = try {
            IDN.toASCII(hostPart.trimEnd('.'), IDN.ALLOW_UNASSIGNED).lowercase()
        } catch (e: Exception) {
            return null
        }
        if (!host.contains('.') && !host.startsWith("[")) return null
        val url = "$scheme://$host$path"
        return ParsedLink(cleaned, url, scheme, host, registrable(host), hasUserInfo, path)
    }

    fun isIp(host: String): Boolean =
        host.startsWith("[") || Regex("""^\d{1,3}(\.\d{1,3}){3}$""").matches(host)

    /** Il nome registrato del sito: "www.login.poste.it" -> "poste.it". */
    fun registrable(host: String): String {
        if (isIp(host)) return host
        val labels = host.split('.').filter { it.isNotEmpty() }
        if (labels.size <= 2) return labels.joinToString(".")
        val lastTwo = labels.takeLast(2).joinToString(".")
        return if (lastTwo in secondLevel) labels.takeLast(3).joinToString(".") else lastTwo
    }

    /** Il dominio da controllare nelle liste e i suoi domini "padre" fino al registrabile. */
    fun hostChain(host: String): List<String> {
        val reg = registrable(host)
        val out = mutableListOf<String>()
        var h = host
        while (true) {
            out += h
            if (h == reg || !h.contains('.')) break
            h = h.substringAfter('.')
        }
        return out
    }
}
