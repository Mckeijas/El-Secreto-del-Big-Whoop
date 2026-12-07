// Módulo con el código Java de ScummVM para Android (backends/platform/android) y sus recursos.
// El paquete tiene que ser org.scummvm.scummvm: libscummvm.so busca las clases por ese nombre (JNI).
// src/main/java, res y assets los copia tools/build_scummvm_android.sh desde el commit fijado.
// No editar esos ficheros a mano: los cambios a ScummVM van como parches en patches/.
plugins {
    id("com.android.library")
}

android {
    namespace = "org.scummvm.scummvm"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }

    lint {
        // El código es de ScummVM tal cual; sus avisos no deben parar la compilación.
        abortOnError = false
    }
}

dependencies {
    implementation("androidx.annotation:annotation:1.10.0")
}
