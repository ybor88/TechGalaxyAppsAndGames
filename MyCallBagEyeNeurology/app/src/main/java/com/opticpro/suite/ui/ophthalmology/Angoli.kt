// Optools — assi in notazione TABO, condivisi dagli strumenti con un quadrante. © Roberto Di Flumeri
package com.opticpro.suite.ui.ophthalmology

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Asse 0-180° TABO guardando il paziente: 0° a destra di chi guarda, in senso antiorario (sullo schermo la y va verso il basso). */
fun asseTabo(centro: Offset, p: Offset): Float {
    val a = Math.toDegrees(atan2((centro.y - p.y).toDouble(), (p.x - centro.x).toDouble())).toFloat()
    return ((a % 180f) + 180f) % 180f
}

/** Punto a distanza [r] dal centro lungo l'asse [gradi]. */
fun puntoAsse(centro: Offset, r: Float, gradi: Float): Offset {
    val t = Math.toRadians(gradi.toDouble())
    return Offset(centro.x + (r * cos(t)).toFloat(), centro.y - (r * sin(t)).toFloat())
}

/** Differenza tra due assi: 178° e 2° distano 4°, non 176°. */
fun scartoAssi(a: Float, b: Float): Float = (abs(a - b) % 180f).let { minOf(it, 180f - it) }
