plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "io.github.crazyvibes.backgroundaudit.testapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.crazyvibes.backgroundaudit.testapp"
        minSdk = 21
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // Published build, fetched from JitPack — what a real consumer would use.
    implementation("com.github.crazyvibes:background-audit:v0.1.0")

    // Local integration — uncomment this line and the includeBuild block in
    // settings.gradle.kts (and comment the JitPack line above) to build against your
    // live local source instead, e.g. to test an unreleased change before tagging.
    // implementation("io.github.crazyvibes:background-audit:0.1.0")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("com.google.android.material:material:1.12.0")
}
