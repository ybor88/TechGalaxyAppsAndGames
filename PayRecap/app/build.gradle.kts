// PayRecap — © Roberto Di Flumeri
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.payrecap.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.payrecap.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 7
        versionName = "1.4.0"
        // telefoni ARM a 32/64 bit + emulatore x86_64 (la x86 a 32 bit pesa 11 MB e non serve)
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }

    buildFeatures {
        compose = true
        buildConfig = true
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

    buildTypes {
        // si distribuisce questo pacchetto (stessa firma di sempre): "debuggable" lo rallenterebbe molto. Per le prove: -Pprova
        debug { isDebuggable = project.hasProperty("prova") }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    packaging {
        jniLibs.useLegacyPackaging = true // librerie compresse: APK più leggero
        // tabelle della crittografia post-quantum di BouncyCastle: non servono per aprire i PDF protetti
        resources.excludes += setOf("META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*", "org/bouncycastle/pqc/**")
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Archivio locale dei cedolini (tutto resta sul telefono)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Lettura del testo dai PDF (anche protetti da password) e rendering delle pagine scansionate
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    // Esegue i modelli OCR inclusi nell'APK (assets/ocr) per foto e scansioni: nessuna connessione
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.20.0")
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    testImplementation("junit:junit:4.13.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
