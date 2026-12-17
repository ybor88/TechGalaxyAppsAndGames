// Copyright © Roberto Di Flumeri
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Firma della release: keystore.properties di questo progetto o, se manca, quello di AIForgeApp
// (stessa chiave "Roberto Di Flumeri" delle altre app). Senza nessuno dei due si firma con la chiave debug.
val keystoreFile = listOf(rootProject.file("keystore.properties"), rootProject.file("../AIForgeApp/keystore.properties"))
    .firstOrNull { it.exists() }
val keystoreProperties = Properties().apply { keystoreFile?.inputStream()?.use { load(it) } }

android {
    namespace = "com.scamradar.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.scamradar.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"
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
        unitTests.isReturnDefaultValues = true
    }
    signingConfigs {
        create("release") {
            if (keystoreFile != null) {
                storeFile = File(keystoreFile.parentFile, keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (keystoreFile != null) "release" else "debug")
            // Solo i processori dei telefoni: le librerie native dell'OCR pesano ~10 MB per processore.
            // Con -PwithX86 si aggiunge x86_64 per provare la release sull'emulatore.
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
                if (project.hasProperty("withX86")) abiFilters += "x86_64"
            }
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

    // Rete: età dei domini (RDAP / whois), liste di siti pericolosi, link accorciati.
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // OCR sul dispositivo per gli screenshot, con il modello incluso nell'APK: funziona subito, anche
    // senza Google Play Services (es. telefoni Huawei) e senza internet.
    implementation("com.google.mlkit:text-recognition:16.0.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    // org.json vero nei test JVM (quello di android.jar è uno stub).
    testImplementation("org.json:json:20240303")
}
