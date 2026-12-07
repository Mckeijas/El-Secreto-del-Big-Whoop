import com.android.build.api.artifact.SingleArtifact
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Versión de la app. Para instalar encima de la anterior: subir esto y versionCode (y firmar con la misma clave).
val versionApp = "0.0.45"

// Nombre del APK que genera Android Studio: BigWhoop-<versión>-<debug|release>.apk
// (el sufijo del tipo de compilación lo añade siempre Android Studio).
base {
    archivesName.set("BigWhoop-$versionApp")
}

// Firma propia (D-019): keystore.properties en la raíz del proyecto (fuera de git) dice dónde está
// la clave. Con ella, cada APK nueva se instala encima de la anterior desde cualquier PC. Sin ese
// fichero se firma con la clave de depuración de este PC (y en otro PC no se podría actualizar).
val firma: Properties? = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { f ->
    Properties().apply { f.inputStream().use { load(it) } }
}

// Credenciales de desarrollador de ScreenScraper (D-020): screenscraper.properties en la raíz del
// proyecto (fuera de git), con devid, devpassword y softname. Las da ScreenScraper a quien las pide
// en su foro para un programa gratuito. Sin ese fichero, la descarga de vídeos queda desactivada.
val screenScraper: Properties = Properties().apply {
    rootProject.file("screenscraper.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun textoBuildConfig(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.bigwhoop.launcher"

    signingConfigs {
        if (firma != null) {
            create("personal") {
                storeFile = file(firma.getProperty("storeFile"))
                storePassword = firma.getProperty("storePassword")
                keyAlias = firma.getProperty("keyAlias")
                keyPassword = firma.getProperty("keyPassword")
            }
        }
    }

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.bigwhoop.launcher"
        minSdk = 26
        targetSdk = 37
        versionCode = 45
        versionName = versionApp

        buildConfigField("String", "SS_DEVID", textoBuildConfig(screenScraper.getProperty("devid", "")))
        buildConfigField("String", "SS_DEVPASSWORD", textoBuildConfig(screenScraper.getProperty("devpassword", "")))
        buildConfigField("String", "SS_SOFTNAME", textoBuildConfig(screenScraper.getProperty("softname", "BigWhoop")))

        ndk {
            // Solo compilamos el motor para arm64 (Odin 2 Portal, AYN Thor, Retroid Classic).
            abiFilters += "arm64-v8a"
        }
    }

    buildTypes {
        debug {
            // La app que se instala en los dispositivos es esta (com.bigwhoop.launcher.debug): sus
            // partidas y ajustes viven en sus datos privados, así que el nombre no se cambia.
            applicationIdSuffix = ".debug"
            if (firma != null) signingConfig = signingConfigs.getByName("personal")
        }
        release {
            // Mismo paquete que debug (D-022): se instala encima sin perder partidas ni ajustes, pero
            // sin modo depuración (Compose va más fluido). Para investigar con adb run-as, compilar debug.
            applicationIdSuffix = ".debug"
            // Sin R8 de momento: ScummVM llama a su código Java desde C++ por nombre.
            isMinifyEnabled = false
            if (firma != null) signingConfig = signingConfigs.getByName("personal")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Copia limpia del APK: <proyecto>-<versión>.apk, p. ej. BigWhoop-0.0.2.apk (sin espacio, para adb).
// AGP 9 no deja quitar el sufijo -debug/-release del APK que genera, así que al terminar cada
// compilación se copia con el nombre exacto a build-out/apk/<debug|release>/.
androidComponents {
    onVariants { variant ->
        val nombreVariante = variant.name.replaceFirstChar { it.uppercase() }
        val version = variant.outputs.single().versionName
        val copiar = tasks.register<Copy>("copiarApk$nombreVariante") {
            from(variant.artifacts.get(SingleArtifact.APK)) {
                // Solo el APK de esta compilación: si en la carpeta hay otro (de otra versión o de
                // otro proyecto), no se copia ni choca con el nombre final.
                include("BigWhoop-${versionApp}-${variant.name}.apk")
                rename { "BigWhoop-${version.get()}.apk" }
            }
            into(rootProject.layout.projectDirectory.dir("build-out/apk/${variant.name}"))
        }
        tasks.matching { it.name == "assemble$nombreVariante" || it.name == "package$nombreVariante" }
            .configureEach { finalizedBy(copiar) }
    }
}

dependencies {
    implementation(project(":scummvm-glue"))

    // Compose 1.13 (BOM 2026.11+) pide compileSdk 37.1; nos quedamos en 37.0 como ScummVM.
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")

    // Vídeos de vista previa de la ficha
    implementation("androidx.media3:media3-exoplayer:1.10.1")
    implementation("androidx.media3:media3-ui:1.10.1")

    testImplementation("junit:junit:4.13.2")
    // org.json de verdad para las pruebas (el de android.jar no funciona fuera del dispositivo)
    testImplementation("org.json:json:20250517")
}
