plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("kotlin-parcelize")
    id("com.google.devtools.ksp")
}

// Keep the pinned upstream Cronet artifact downloader available as an explicit task.
apply(from = "download.gradle")
apply(from = "cronet-loader.gradle")

val cronetVersion = providers.gradleProperty("CronetVersion").get()
val cronetMainVersion = providers.gradleProperty("CronetMainVersion").get()

android {
    namespace = "io.legado.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.badcat.client"
        minSdk = 29
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 1
        versionName = "0.1.0-integration"
        buildConfigField("String", "Cronet_Version", "\"$cronetVersion\"")
        buildConfigField("String", "Cronet_Main_Version", "\"$cronetMainVersion\"")
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
        dataBinding = true
    }

    buildTypes {
        getByName("release") {
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "cronet-proguard-rules.pro")
        }
    }

    // Hutool crypto/core both package META-INF/INDEX.LIST; exclude the duplicate
    // Java resource so Android packaging can merge the app and instrumentation APK.
    packaging {
        resources {
            excludes += "META-INF/INDEX.LIST"
        }
    }

    // Robolectric must receive the Android Gradle Plugin's merged manifest/resources/assets.
    // Without this, ApplicationProvider contexts have no packaged app assets in JVM tests.
    testOptions {
        unitTests.isIncludeAndroidResources = true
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

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    testLogging {
        events("started", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

dependencies {
    implementation("cn.wanghaomiao:JsoupXpath:2.5.3")
    // Pinned Sora code editor and TextMate grammar/highlighting engine.
    implementation(platform("io.github.rosemoe:editor-bom:0.24.6"))
    implementation("io.github.rosemoe:editor")
    implementation("io.github.rosemoe:language-textmate")
    // Pinned upstream application-context and Android system-service helpers.
    implementation("com.louiscad.splitties:splitties-appctx:3.0.0")
    implementation("com.louiscad.splitties:splitties-systemservices:3.0.0")
    implementation("com.louiscad.splitties:splitties-views:3.0.0")
    implementation("com.caverock:androidsvg-aar:1.4")
    // Pinned BitmapUtils stack-blur backend used by ThemeConfig background images.
    implementation("com.github.TomasValenta:renderscript-intrinsics-replacement-toolkit:8eaa829ddd")
    implementation(project(":integration-contract"))
    // Pinned upstream AndroidX runtime/UI dependencies required by the Legado source helpers.
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.collection:collection:1.6.0")
    implementation("androidx.fragment:fragment-ktx:1.8.9")
    implementation("androidx.activity:activity-ktx:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-service:2.10.0")
    implementation("androidx.documentfile:documentfile:1.1.0")
    implementation("androidx.preference:preference-ktx:1.2.1")
    implementation("androidx.webkit:webkit:1.14.0")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    // Pinned upstream RowUi/FlexChildStyle model dependency.
    implementation("com.google.android.flexbox:flexbox:3.0.0")
    ksp("androidx.room:room-compiler:2.8.4")
    implementation(project(":legado-rhino"))
    implementation(project(":legado-model-runtime"))
    // The login-form host validates JSON state and action envelopes with the same parser baseline.
    implementation("com.github.bumptech.glide:glide:5.0.7")
    ksp("com.github.bumptech.glide:ksp:5.0.7")
    implementation("com.google.code.gson:gson:2.14.0")
    // Pinned JsonPath context and typed reader extensions used by upstream import/runtime flows.
    implementation("com.jayway.jsonpath:json-path:3.0.0")
    // Pinned upstream chapter-title matching dependency used by BookHelp.getDurChapter().
    implementation("org.apache.commons:commons-text:1.13.1")
    // The app hosts coroutine-based source catalog operations and background engine calls.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    // Pinned Cronet 152 Java API/runtime classes; only the native implementation JAR is adapted.
    implementation(fileTree("cronetlib") {
        include("*.jar", "*.aar")
        exclude("cronet_impl_native_java.jar")
    }.builtBy("downloadCronet"))
    implementation(files("$buildDir/cronet-dynamic/cronet_impl_native_java.jar").builtBy("adaptCronetLoader"))
    // The Android host supplies a persistent CookieJar to the shared source HTTP client.
    implementation("com.squareup.okhttp3:okhttp:5.4.0")
    // Pinned Legado Media3 playback/data-source API baseline (1.10.1).
    implementation("androidx.media3:media3-exoplayer:1.10.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.10.1")
    implementation("androidx.media3:media3-database:1.10.1")
    implementation("androidx.media3:media3-ui:1.10.1")
    // Pinned AndroidX compatibility media APIs for audio focus and MediaSession.
    implementation("androidx.media:media:1.8.0")
    // Pinned Legado crypto helpers for asymmetric ciphers and signatures.
    implementation("cn.hutool:hutool-crypto:5.8.22")
    implementation("org.bouncycastle:bcprov-jdk18on:1.86")
    // Pinned Legado archive engine: native libarchive supports ZIP/RAR/7z on Android API 21+.
    implementation("me.zhanghai.android.libarchive:library:1.1.6")
    // Legado uses this dictionary-backed converter for its @js t2s/s2t helpers.
    implementation("com.github.liuyueyi:quick-transfer-core:0.2.17")
    implementation("org.jsoup:jsoup:1.23.2")
    // Pinned Legado dictionary Markdown renderer and its HTML/table/Glide plugins.
    implementation("io.noties.markwon:core:4.6.2")
    implementation("io.noties.markwon:image-glide:4.6.2")
    implementation("io.noties.markwon:ext-tables:4.6.2")
    implementation("io.noties.markwon:html:4.6.2")
    testImplementation("junit:junit:4.13.2")
    testImplementation(kotlin("test"))
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("org.robolectric:robolectric:4.16.1")
    androidTestImplementation("androidx.test:core:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.room:room-testing:2.8.4")
}


// Room schema generation is a second-layer Android acceptance gate. Keep KSP out of
// the first-layer JVM suite; expose the freshly generated schema only to androidTest.
val roomSchemaAndroidTestAssets = layout.buildDirectory.dir("generated/roomSchemaAndroidTestAssets")
android.sourceSets.getByName("androidTest").assets.srcDir(roomSchemaAndroidTestAssets)
val prepareRoomSchemaAndroidTestAssets = tasks.register<org.gradle.api.tasks.Copy>("prepareRoomSchemaAndroidTestAssets") {
    dependsOn("kspDebugKotlin")
    from(layout.projectDirectory.file("schemas/app.badcat.client.storage.LegadoCoreDatabase/11.json"))
    into(roomSchemaAndroidTestAssets)
    rename { "room-schema.json" }
}
tasks.matching { it.name == "mergeDebugAndroidTestAssets" }.configureEach {
    dependsOn(prepareRoomSchemaAndroidTestAssets)
}
