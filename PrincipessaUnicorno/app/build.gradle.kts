// Vesti la Principessa Unicorno Android: guscio nativo della web app (stesse pagine di AIForge/pwa/PrincipessaUnicorno, incluse nell'APK).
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
val webSrc = rootProject.file("../AIForge/pwa/PrincipessaUnicorno")
val webOut = layout.buildDirectory.dir("generated/principessaunicorno-web")
val syncWeb by tasks.registering(Sync::class) {
    from(webSrc) { exclude("sw.js", "manifest.webmanifest", ".htaccess", "_*", "package.json", "icon-512.png", "icon-maskable-512.png") }
    into(webOut.map { it.dir("web") })
}

android {
    namespace = "com.principessaunicorno.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.principessaunicorno.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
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
            // L'APK di start.bat e' firmato con la stessa chiave della release: si installano uno sopra l'altro.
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

}

tasks.named("preBuild") { dependsOn(syncWeb) }

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.webkit)
}
