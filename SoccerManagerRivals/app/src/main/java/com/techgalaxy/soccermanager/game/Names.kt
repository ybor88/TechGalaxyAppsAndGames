// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.game

/** Nomi di fantasia: nessun club o calciatore reale. */
object Names {
    val first = listOf(
        "Marco", "Luca", "Matteo", "Andrea", "Davide", "Simone", "Federico", "Lorenzo", "Alessio", "Gabriele",
        "Riccardo", "Tommaso", "Nicola", "Stefano", "Diego", "Mattia", "Samuele", "Edoardo", "Pietro", "Giacomo",
        "Leo", "Elia", "Filippo", "Jonas", "Malik", "Hugo", "Iker", "Teo", "Bruno", "Rafael",
        "Ivan", "Kevin", "Omar", "Yuri", "Nico", "Sami", "Emil", "Arturo", "Dario", "Enzo",
    )
    val last = listOf(
        "Rossetti", "Bianchini", "Ferraro", "Galli", "Conte", "Marino", "Greco", "Lombardo", "Moretti", "Barbieri",
        "Fontana", "Santoro", "Mariani", "Rinaldi", "Caruso", "Ferrara", "Testa", "Gatti", "Pellegrini", "Palumbo",
        "Sanna", "Farina", "Monti", "Leone", "Longo", "Gentile", "Martinelli", "Vitale", "Serra", "Coppola",
        "De Santis", "Orlando", "Neri", "Fabbri", "Villa", "Riva", "Bassi", "Valli", "Costa", "Draghi",
        "Okafor", "Lindqvist", "Moreau", "Kovac", "Silva", "Navarro", "Brandt", "Haddad", "Novak", "Duarte",
    )

    /** Club della lega: nome, sigla, colore principale, secondario. */
    val clubs = listOf(
        Triple("Atletico Vesuvio", "ATV", 0xFF1E5BD8 to 0xFFFFFFFF),
        Triple("Real Laguna", "RLG", 0xFF7A1FD0 to 0xFFFFD54A),
        Triple("Sporting Aurora", "SPA", 0xFFE53935 to 0xFF111111),
        Triple("Dinamo Alpina", "DNA", 0xFF00897B to 0xFFFFFFFF),
        Triple("Union Fenice", "UNF", 0xFFFF8F00 to 0xFF1A237E),
        Triple("Olimpia Riviera", "OLR", 0xFF29B6F6 to 0xFF0D47A1),
        Triple("Racing Etna", "RCE", 0xFF212121 to 0xFFE53935),
        Triple("Inter Colline", "INC", 0xFF2E7D32 to 0xFFFFEB3B),
        Triple("Virtus Faro", "VFR", 0xFFD81B60 to 0xFFFFFFFF),
        Triple("Stella Polare", "STP", 0xFF3949AB to 0xFFB0BEC5),
        Triple("Leoni del Golfo", "LDG", 0xFFFFC107 to 0xFF3E2723),
        Triple("Tritoni Adriatico", "TRA", 0xFF00ACC1 to 0xFF004D40),
        Triple("Grifoni Città", "GRC", 0xFF6D4C41 to 0xFFFFE0B2),
        Triple("Falchi Pianura", "FLP", 0xFF8E24AA to 0xFFFFFFFF),
        Triple("Lupi Montani", "LPM", 0xFF455A64 to 0xFFFF7043),
        Triple("Corsari Isola", "CRI", 0xFF000000 to 0xFF00E676),
    )

    val managers = listOf(
        "Mister_Vento", "TikiTakaPro", "CatenaccioKing", "Bomber88", "GegenPress", "ZonaMista",
        "Falso9", "ParkTheBus", "Trequartista", "LiberoAlto", "Regista10", "CornerKing",
    )

    val kitColors = listOf(
        0xFF1E5BD8, 0xFFE53935, 0xFF2E7D32, 0xFFFFC107, 0xFF7A1FD0, 0xFF111111,
        0xFFFFFFFF, 0xFFFF8F00, 0xFF29B6F6, 0xFFD81B60, 0xFF00897B, 0xFF6D4C41,
    )
}
