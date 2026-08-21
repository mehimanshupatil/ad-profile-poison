plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.adnoise.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.adnoise.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    sourceSets {
        getByName("main").assets.srcDirs("$buildDir/generated/assets")
    }
}

// urls.json lives once at the repo root; copy it into assets at build time
// instead of keeping a second checked-in copy that could drift.
val copyUrlPool by tasks.registering(Copy::class) {
    from(rootProject.file("urls.json"))
    into("$buildDir/generated/assets")
}

tasks.named("preBuild") {
    dependsOn(copyUrlPool)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Compose
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Lifecycle / foreground detection (app-open-state mode selection)
    implementation("androidx.lifecycle:lifecycle-process:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")

    // WorkManager (chained noise-session scheduling)
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Room (entities/DAOs land in a follow-up task; wiring the deps now)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // GAID (used by the reset-nudge worker; wiring the dep now)
    implementation("com.google.android.gms:play-services-ads-identifier:18.1.0")

    // Background-mode noise dispatch
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
