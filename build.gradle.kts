// Versiones de los plugins de todo el proyecto.
// AGP 9.5.2 es la misma versión con la que ScummVM compila su código Java (commit de D-001).
plugins {
    id("com.android.application") version "9.5.2" apply false
    id("com.android.library") version "9.5.2" apply false
    // AGP 9 compila Kotlin por sí mismo; esta línea solo fija la versión de Kotlin,
    // que tiene que coincidir con la del plugin de Compose.
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
