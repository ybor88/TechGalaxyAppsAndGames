// © Roberto Di Flumeri
package com.opticpro.suite.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.navigation.compose.currentBackStackEntryAsState
import com.opticpro.suite.ui.common.CalibrationScreen
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.opticpro.suite.ui.calculators.*
import com.opticpro.suite.ui.common.ToolListScreen
import com.opticpro.suite.ui.emergency.CobaltBlueLightScreen
import com.opticpro.suite.ui.emergency.GoniometroScreen
import com.opticpro.suite.ui.emergency.PupilGaugeScreen
import com.opticpro.suite.ui.emergency.VeinFinderScreen
import com.opticpro.suite.ui.home.HomeScreen
import com.opticpro.suite.ui.neurology.ClockDrawingScreen
import com.opticpro.suite.ui.neurology.DermatomeMapScreen
import com.opticpro.suite.ui.neurology.NihStrokeScaleScreen
import com.opticpro.suite.ui.neurology.OknDrumScreen
import com.opticpro.suite.ui.neurology.PenlightScreen
import com.opticpro.suite.ui.neurology.VomsScreen
import com.opticpro.suite.ui.ophthalmology.AstigmatismDialScreen
import com.opticpro.suite.ui.ophthalmology.AxisFinderIolScreen
import com.opticpro.suite.ui.ophthalmology.ColorVisionTestScreen
import com.opticpro.suite.ui.ophthalmology.ExophthalmometerScreen
import com.opticpro.suite.ui.ophthalmology.FundusPhotographyScreen
import com.opticpro.suite.ui.ophthalmology.LensometerAiScreen
import com.opticpro.suite.ui.ophthalmology.PlacidoTopographyScreen
import com.opticpro.suite.ui.ophthalmology.RefractionBedsideScreen
import com.opticpro.suite.ui.ophthalmology.SlitLampPhotographyScreen
import com.opticpro.suite.ui.ophthalmology.StrabismusSelfieScreen
import com.opticpro.suite.ui.optometry.*

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    // due tocchi veloci su "indietro" non devono svuotare la navigazione (schermo nero), né aprire due volte lo strumento
    val indietro: () -> Unit = { if (navController.previousBackStackEntry != null) navController.popBackStack() }
    val vai: (String) -> Unit = { navController.navigate(it) { launchSingleTop = true } }
    val calibra = { vai("calibrazione") }
    val dove by navController.currentBackStackEntryAsState()
    val view = LocalView.current
    val inStrumento = dove?.destination?.route.let { it != null && it != "home" && !it.startsWith("category") }
    SideEffect { view.keepScreenOn = inStrumento } // durante un test lo schermo resta acceso

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(onCategoryClick = { vai("category/$it") })
        }
        composable(
            "category/{categoryId}",
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) { entry ->
            val categoryId = entry.arguments?.getString("categoryId")
            val category = ToolsCatalog.all.first { it.id == categoryId }
            ToolListScreen(
                category = category,
                onBack = indietro,
                onToolClick = vai
            )
        }
        composable("calibrazione") { CalibrationScreen(onBack = indietro) }

        // Optometria
        composable("vision_chart") { VisionChartScreen(onBack = indietro, onCalibrate = calibra) }
        composable("pd_measurement") { PdMeasurementScreen(onBack = indietro) }
        composable("amsler_grid") { AmslerGridScreen(onBack = indietro) }
        composable("duochrome") { DuochromeScreen(onBack = indietro) }
        composable("contrast_sensitivity") { ContrastSensitivityScreen(onBack = indietro) }
        composable("worth_4_dot") { Worth4DotScreen(onBack = indietro) }
        composable("anisometropia") { AnisometropiaScreen(onBack = indietro) }
        composable("crowding_bars") { CrowdingBarsScreen(onBack = indietro, onCalibrate = calibra) }
        composable("near_point_accommodation") { NearPointAccommodationScreen(onBack = indietro) }

        // Oftalmologia
        composable("lensometer_ai") { LensometerAiScreen(onBack = indietro) }
        composable("astigmatism_dial") { AstigmatismDialScreen(onBack = indietro) }
        composable("color_vision_test") { ColorVisionTestScreen(onBack = indietro) }
        composable("placido_topography") { PlacidoTopographyScreen(onBack = indietro) }
        composable("exophthalmometer") { ExophthalmometerScreen(onBack = indietro) }
        composable("refraction_bedside") { RefractionBedsideScreen(onBack = indietro) }
        composable("fundus_photography") { FundusPhotographyScreen(onBack = indietro) }
        composable("slit_lamp_photography") { SlitLampPhotographyScreen(onBack = indietro) }
        composable("axis_finder_iol") { AxisFinderIolScreen(onBack = indietro) }
        composable("strabismus_selfie") { StrabismusSelfieScreen(onBack = indietro) }

        // Neurologia
        composable("clock_drawing") { ClockDrawingScreen(onBack = indietro) }
        composable("nih_stroke_scale") { NihStrokeScaleScreen(onBack = indietro) }
        composable("voms") { VomsScreen(onBack = indietro) }
        composable("penlight") { PenlightScreen(onBack = indietro) }
        composable("okn_drum") { OknDrumScreen(onBack = indietro) }
        composable("dermatome_map") { DermatomeMapScreen(onBack = indietro) }

        // Urgenza
        composable("pupil_gauge") { PupilGaugeScreen(onBack = indietro, onCalibrate = calibra) }
        composable("cobalt_blue_light") { CobaltBlueLightScreen(onBack = indietro) }
        composable("vein_finder") { VeinFinderScreen(onBack = indietro) }
        composable("goniometro") { GoniometroScreen(onBack = indietro) }

        // Calcolatori
        composable("calc_bmi") { BmiCalculatorScreen(onBack = indietro) }
        composable("calc_chads_vasc") { ChadsVascCalculatorScreen(onBack = indietro) }
        composable("calc_gcs") { GcsCalculatorScreen(onBack = indietro) }
        composable("calc_qtc") { QtcCalculatorScreen(onBack = indietro) }
        composable("calc_cockcroft_gault") { CockcroftGaultCalculatorScreen(onBack = indietro) }
        composable("calc_ckd_epi") { CkdEpiCalculatorScreen(onBack = indietro) }
        composable("calc_wells_dvt") { WellsDvtCalculatorScreen(onBack = indietro) }
        composable("calc_wells_pe") { WellsPeCalculatorScreen(onBack = indietro) }
    }
}
