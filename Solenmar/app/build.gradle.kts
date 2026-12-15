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
    namespace = "com.aiforge.solenmar"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.aiforge.solenmar"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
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
        }
    }
}

// Il gioco è lo stesso della versione web: prima di ogni build si copia web/ dentro gli asset dell'app.
val copyGame by tasks.registering(Copy::class) {
    from(rootProject.file("web")) {
        include("index.html", "solenmar.js", "solenmar.css", "img/**")
    }
    into(layout.projectDirectory.dir("src/main/assets/game"))
}
tasks.named("preBuild") { dependsOn(copyGame) }
