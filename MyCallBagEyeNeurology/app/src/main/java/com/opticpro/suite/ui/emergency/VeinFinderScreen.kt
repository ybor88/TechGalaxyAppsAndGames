// © Roberto Di Flumeri
package com.opticpro.suite.ui.emergency

import androidx.compose.runtime.Composable
import com.opticpro.suite.ui.common.CameraCaptureScreen

/** Vein finder: torcia radente e contrasto naturale (nessun filtro IR reale, che richiede hardware dedicato). */
@Composable
fun VeinFinderScreen(onBack: () -> Unit) {
    CameraCaptureScreen(
        title = "Vein finder",
        instructions = "Accendi la torcia, illumina la cute di taglio e osserva il contrasto delle vene superficiali. " +
            "Nota: non è un vero imaging a infrarossi (richiederebbe hardware dedicato), ma un ausilio visivo.",
        onBack = onBack,
        albumName = "Optools/Vene"
    )
}
