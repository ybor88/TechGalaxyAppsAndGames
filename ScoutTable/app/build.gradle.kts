plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

// Avatar 3D dei giocatori: stessi file della web app (AIForge/pwa/ScoutTable/avatar), copiati a ogni build.
val syncAvatar by tasks.registering(Sync::class) {
    from(rootProject.file("../AIForge/pwa/ScoutTable/avatar")) { exclude("package.json") }
    into(layout.buildDirectory.dir("generated/avatarAssets/avatar"))
}

android {
    namespace = "com.scouttable.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.scouttable.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 12
        versionName = "0.3.9"
    }

    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/avatarAssets"))

    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    // File di prova del gioco: restano fuori dall'APK.
    androidResources {
        ignoreAssetsPattern = "!*.mjs:!.svn:!.git:!.ds_store:!*.scc:.*:!CVS:!thumbs.db:!picasa.ini:!*~"
    }

    testOptions {
        // Test JVM dei parser: le classi Android eventualmente toccate restituiscono valori di default.
        unitTests.isReturnDefaultValues = true
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Versione con la partita simulata (src/game), solo per uso personale: app separata, mai sul portale.
        create("game") {
            initWith(getByName("debug"))
            matchingFallbacks += "debug"
            applicationIdSuffix = ".game"
            versionNameSuffix = "-game"
        }
    }
}

// La versione game ha un numero suo: va avanti senza toccare quella del portale.
androidComponents { onVariants(selector().withBuildType("game")) { v -> v.outputs.forEach { it.versionCode.set(18); it.versionName.set("0.11.0-game") } } }

tasks.named("preBuild") { dependsOn(syncAvatar) }

dependencies {
    // Avatar 3D: pagina locale servita alla WebView come https (moduli JavaScript e modelli)
    implementation("androidx.webkit:webkit:1.11.0")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Persistenza locale
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Revisione mensile in background
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Import/export immagini da URL
    implementation("io.coil-kt:coil-compose:2.6.0")
    // Gli stemmi delle squadre di Proballers (secondo logo, basket) sono in formato SVG: Coil non
    // lo decodifica senza questo modulo, e senza fallisce silenziosamente mostrando l'avatar con
    // le iniziali al posto del logo reale (vedi ScoutTableApp.kt).
    implementation("io.coil-kt:coil-svg:2.6.0")

    // Rete (lookup giocatori, immagini) e backup dati (export/import via selettore file di sistema)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Parsing HTML per le statistiche di carriera (Proballers)
    implementation("org.jsoup:jsoup:1.17.2")

    // OCR sul dispositivo: statistiche lette da un'immagine caricata dall'utente (vedi data/ocr/StatsOcr.kt).
    // Variante Google Play Services: il modello lo scarica Play (vedi AndroidManifest), invece di
    // aggiungere ~40 MB di librerie native all'APK come la variante con il modello incluso.
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    // Test JVM dei parser (pagine reali salvate in src/test/resources/fixtures) e del motore di simulazione
    testImplementation("junit:junit:4.13.2")
    // org.json vero nei test JVM (quello di android.jar è uno stub che non legge nulla).
    testImplementation("org.json:json:20240303")
}
