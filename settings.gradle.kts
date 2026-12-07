pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Big Whoop"

// Launcher propio (Kotlin + Compose)
include(":app")
// Código Java de ScummVM para Android, sin modificar. Lo rellena tools/build_scummvm_android.sh.
include(":scummvm-glue")
