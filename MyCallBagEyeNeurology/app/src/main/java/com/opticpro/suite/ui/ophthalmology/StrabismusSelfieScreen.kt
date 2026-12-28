// © Roberto Di Flumeri
package com.opticpro.suite.ui.ophthalmology

import androidx.camera.core.CameraSelector
import androidx.compose.runtime.Composable
import com.opticpro.suite.ui.common.CalibratedMeasureScreen
import com.opticpro.suite.ui.common.it

/**
 * Test di Hirschberg: misura lo spostamento del riflesso corneale dalla luce e lo converte
 * in deviazione stimata usando il rapporto approssimativo 1mm ≈ 22 prismi diottrici (Δ).
 */
@Composable
fun StrabismusSelfieScreen(onBack: () -> Unit) {
    CalibratedMeasureScreen(
        title = "Test strabismo (Hirschberg)",
        instructions = "1) Il paziente fissa una luce puntiforme accanto alla fotocamera; tocca \"Blocca immagine\". 2) Marker BLU sui due bordi " +
            "dell'iride dell'occhio deviato (diametro medio 11,7 mm). 3) Marker VERDI: uno al centro della pupilla, l'altro sul riflesso corneale dello stesso occhio. " +
            "Riflesso verso il naso = exotropia, verso la tempia = esotropia.",
        onBack = onBack,
        defaultRefWidthMm = "11,7",
        resultLabel = "Deviazione stimata:",
        facing = CameraSelector.LENS_FACING_BACK,
        computeResult = { mm -> "${mm.it(1)} mm ≈ ${(mm * 22).it(0)}Δ" }
    )
}
