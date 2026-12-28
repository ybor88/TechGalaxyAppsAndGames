// © Roberto Di Flumeri
package com.opticpro.suite.ui.optometry

import androidx.compose.runtime.Composable
import com.opticpro.suite.ui.common.CalibratedMeasureScreen
import com.opticpro.suite.ui.common.it

/**
 * Metodo "carta di calibrazione": 2 marker sui bordi di un oggetto di larghezza nota (carta di credito, 85,6 mm)
 * e 2 marker sulle pupille. PD = distanza(pupille) / distanza(calibrazione) × larghezza nota.
 */
@Composable
fun PdMeasurementScreen(onBack: () -> Unit) {
    CalibratedMeasureScreen(
        title = "Misurazione PD",
        instructions = "1) Tieni una carta di credito appoggiata alla fronte, sullo stesso piano degli occhi, e guarda la fotocamera. " +
            "2) Tocca \"Blocca immagine\". 3) Trascina i marker BLU sui bordi della carta e i marker VERDI al centro di ciascuna pupilla. " +
            "Da vicino gli occhi convergono: la PD da lontano è circa 2-4 mm in più.",
        onBack = onBack,
        resultLabel = "PD stimata:",
        computeResult = { mm -> "${mm.it(1)} mm" }
    )
}
