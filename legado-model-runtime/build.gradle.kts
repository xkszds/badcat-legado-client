plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("kotlin-parcelize")
}

android {
    namespace = "io.legado.app.modelruntime"
    compileSdk = 36

    defaultConfig {
        minSdk = 28
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}

dependencies {
    api("androidx.annotation:annotation:1.9.1")
    api("androidx.room:room-runtime:2.8.4")
    api("com.google.android.flexbox:flexbox:3.0.0")
    api("com.google.code.gson:gson:2.14.0")
    api("cn.hutool:hutool-crypto:5.8.22")
    api("com.squareup.okhttp3:okhttp:5.4.0")
}
