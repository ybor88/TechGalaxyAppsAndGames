// CookForge — app Android. © Roberto Di Flumeri
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.cookforge.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.cookforge.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        // Server AIForge. Solo per le prove sull'emulatore: ./gradlew assembleDebug -PcookforgeServer=http://10.0.2.2:8765
        buildConfigField("String", "SERVER", "\"" + (project.findProperty("cookforgeServer") ?: "https://www.aiforge-community.it") + "\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // APK di prova installabile anche senza keystore dedicato
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.material.icons.extended)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.play.services.code.scanner) // codice a barre: scanner di Google, senza permesso fotocamera
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303") // org.json reale nei test JVM
}
