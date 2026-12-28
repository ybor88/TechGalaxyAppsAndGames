// ScoutTable Basket: copia di ScoutTable con solo Basket e Basket giovanile. © Roberto Di Flumeri
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

// Firma di release: la stessa chiave dell'app AIForge (AIForgeApp/keystore.properties), niente segreti copiati qui.
val keystoreDir = rootProject.file("../AIForgeApp")
val keystore = Properties().apply {
    val f = File(keystoreDir, "keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.scouttable.app"
    compileSdk = 34

    defaultConfig {
        // ID diverso da ScoutTable: le due app si installano insieme, ognuna con i propri dati.
        applicationId = "com.scouttable.basket"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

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

    testOptions {
        // Test JVM dei parser: le classi Android eventualmente toccate restituiscono valori di default.
        unitTests.isReturnDefaultValues = true
    }
    signingConfigs {
        create("release") {
            if (keystore.containsKey("storeFile")) {
                storeFile = File(keystoreDir, keystore["storeFile"] as String)
                storePassword = keystore["storePassword"] as String
                keyAlias = keystore["keyAlias"] as String
                keyPassword = keystore["keyPassword"] as String
            }
        }
    }
    buildTypes {
        debug {
            if (keystore.containsKey("storeFile")) signingConfig = signingConfigs.getByName("release")
        }
        release {
            if (keystore.containsKey("storeFile")) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dependencies {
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
