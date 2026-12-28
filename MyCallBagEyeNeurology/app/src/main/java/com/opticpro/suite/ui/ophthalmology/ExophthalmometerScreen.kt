// © Roberto Di Flumeri
package com.opticpro.suite.ui.ophthalmology

import androidx.compose.runtime.Composable
import com.opticpro.suite.ui.common.CalibratedMeasureScreen
import com.opticpro.suite.ui.common.it

/** Esoftalmometria: misura la distanza dall'apice corneale al margine orbitario laterale (metodo Hertel manuale assistito da fotocamera calibrata). Valori normali: 12-21mm, differenza interoculare significativa se >2mm. */
@Composable
fun ExophthalmometerScreen(onBack: () -> Unit) {
    CalibratedMeasureScreen(
        title = "Esoftalmometro",
        instructions = "Fotografa il paziente di PROFILO, con una carta di credito alla stessa distanza dell'occhio. 1) Tocca \"Blocca immagine\". " +
            "2) Marker BLU sui bordi della carta. 3) Marker VERDI dal margine orbitario laterale all'apice corneale. " +
            "Normale: 12-21 mm; una differenza tra i due occhi >2 mm è clinicamente significativa.",
        onBack = onBack,
        facing = androidx.camera.core.CameraSelector.LENS_FACING_BACK,
        resultLabel = "Proiezione corneale:",
        computeResult = { mm -> "${mm.toDouble().it(1)} mm" }
    )
}
