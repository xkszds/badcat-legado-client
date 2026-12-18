plugins {
    id("com.google.devtools.ksp") version "2.3.12" apply false
    // Align Kotlin and AGP with the pinned Legado upstream baseline.
    id("com.android.application") version "8.13.2" apply false
    id("com.android.library") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.4.20" apply false
    id("org.jetbrains.kotlin.jvm") version "2.4.20" apply false
    // Pinned upstream Cronet artifact acquisition task plugin.
    id("de.undercouch.download") version "5.7.0" apply false
}
