// GuastoRadar Android: guscio nativo della web app (stesse pagine di AIForge/pwa/GuastoRadar, incluse nell'APK).
// © Roberto Di Flumeri
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

fun props(path: String) = Properties().apply {
    val f = rootProject.file(path)
    if (f.exists()) f.inputStream().use { load(it) }
}
val local = props("local.properties")
// Firma di release: la stessa chiave dell'app AIForge (AIForgeApp/keystore.properties), niente segreti copiati qui.
val keystoreDir = rootProject.file("../AIForgeApp")
val keystore = props("../AIForgeApp/keystore.properties")

// Le pagine dell'app arrivano dalla PWA del portale: un'unica versione per sito e APK.
val webSrc = rootProject.file("../AIForge/pwa/GuastoRadar")
val webOut = layout.buildDirectory.dir("generated/guastoradar-web")
val syncWeb by tasks.registering(Sync::class) {
    from(webSrc) { exclude("sw.js", "manifest.webmanifest", "_*") }
    into(webOut.map { it.dir("web") })
}

android {
    namespace = "com.guastoradar.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.guastoradar.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1"
        resValue("string", "api_base", "https://www.aiforge-community.it")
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
            // Anche l'APK di start.bat è l'app vera: cerca sul sito online ed è firmato con la stessa chiave della
            // release, così si installano uno sopra l'altro. Solo per sviluppare il server in locale si può mettere
            // GUASTORADAR_API=http://10.0.2.2:8099 in local.properties (se non risponde, l'app usa comunque il sito online).
            local.getProperty("GUASTORADAR_API")?.let { resValue("string", "api_base", it) }
            if (keystore.containsKey("storeFile")) signingConfig = signingConfigs.getByName("release")
        }
        release {
            isMinifyEnabled = false
            if (keystore.containsKey("storeFile")) signingConfig = signingConfigs.getByName("release")
        }
    }

    sourceSets["main"].assets.srcDir(webOut.get().asFile)

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        resValues = true
    }
}

tasks.named("preBuild") { dependsOn(syncWeb) }

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.webkit)
}
