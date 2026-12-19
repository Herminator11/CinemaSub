import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    // Typsichere Routen für navigation-compose (@Serializable)
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("io.insert-koin.compiler.plugin")
}

val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val tmdbApiKey: String = localProps.getProperty("TMDB_API_KEY") ?: ""
val subdlApiKey: String = localProps.getProperty("SUBDL_API_KEY") ?: ""

android {
    namespace = "com.cinemasub.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.cinemasub.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "TMDB_API_KEY", "\"$tmdbApiKey\"")
        buildConfigField("String", "SUBDL_API_KEY", "\"$subdlApiKey\"")
    }

    buildTypes {
        debug {
            // Eigene App neben der echten: Testbuilds dürfen com.cinemasub.app
            // und ihre Daten nie überschreiben (siehe CLAUDE.md, Datensicherheit).
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        release {
            isMinifyEnabled = false
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            // Robolectric braucht die App-Ressourcen; Roborazzi schreibt die Screenshots nach ab-test/
            isIncludeAndroidResources = true
            all {
                // Robolectric greift für SDK 36 auf JDK-Interna zu
                it.jvmArgs("--add-exports=java.base/jdk.internal.access=ALL-UNNAMED")
                it.systemProperty("roborazzi.test.record", "true")
                it.systemProperty(
                    "screenshots.dir",
                    providers.gradleProperty("screenshots.dir").orNull
                        ?: layout.buildDirectory.dir("screenshots").get().asFile.path,
                )
            }
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.12.01")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.12.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")

    val room = "2.8.4"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")

    // NextPlayer-based video player (GPL-3.0, see LICENSE-NextPlayer-GPL3)
    implementation(project(":feature:player"))
    implementation(project(":core:common"))
    implementation(project(":core:data"))
    implementation(libs.androidx.navigation.compose)
    implementation(libs.koin.android)
    implementation(libs.koin.annotations)
    // koinViewModel() in Compose, im Scope des NavBackStackEntry
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.coil.compose)
    implementation(libs.androidx.compose.icons)
    implementation(libs.coil.network.okhttp)

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")

    // Screenshot-Tests auf der JVM (ScreenshotTest.kt)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.coil.test)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
