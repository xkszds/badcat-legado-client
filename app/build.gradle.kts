plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.badcat.client"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.badcat.client"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0-integration"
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
    implementation(project(":integration-contract"))
    implementation(project(":legado-rhino"))
    // The login-form host validates JSON state and action envelopes with the same parser baseline.
    implementation("com.google.code.gson:gson:2.14.0")
    // The app hosts coroutine-based source catalog operations and background engine calls.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    // The Android host supplies a persistent CookieJar to the shared source HTTP client.
    implementation("com.squareup.okhttp3:okhttp:5.4.0")
    // Match pinned Legado AnalyzeRule HTML4 scalar entity decoding.
    implementation("org.apache.commons:commons-text:1.13.1")
    // The Rhino facade exposes the same JXNode API returned by pinned Legado XPath rules.
    implementation("cn.wanghaomiao:JsoupXpath:2.5.3")
    // Legado uses this dictionary-backed converter for its @js t2s/s2t helpers.
    implementation("com.github.liuyueyi:quick-transfer-core:0.2.17")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit:2.4.20")
}
