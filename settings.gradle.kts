pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    // Resolve Parcelize from the already pinned Kotlin Gradle plugin artifact.
    // This avoids depending on the separately published plugin-marker metadata,
    // while keeping the implementation version exactly aligned with Kotlin.
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "org.jetbrains.kotlin.plugin.parcelize") {
                useModule("org.jetbrains.kotlin:kotlin-gradle-plugin:${requested.version}")
            }
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // Legado pins a custom Rhino fork that is not published to Maven Central.
        maven { url = uri("$rootDir/third_party/maven") }
        google()
        // Maven Central mirror for the pinned native archive AAR; keep the
        // fallback scoped to this module so other dependencies retain normal resolution.
        maven {
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
            content {
                includeModule("me.zhanghai.android.libarchive", "library")
                includeModule("org.jetbrains.kotlin", "kotlin-parcelize-runtime")
                includeModule("org.robolectric", "nativeruntime-dist-compat")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "BadcatLegadoClient"
include(":app")
include(":integration-contract")
include(":legado-rhino")
include(":legado-runtime")
include(":legado-runtime-poc")
