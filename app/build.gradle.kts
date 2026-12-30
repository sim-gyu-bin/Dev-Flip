plugins {
    alias(libs.plugins.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.devflip"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        applicationId = "app.devflip"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.glance)
    // Glance pulls WorkManager only at runtime; the manifest also references its service for removal.
    implementation(libs.work)
    implementation(libs.datastore)
    implementation(libs.coroutines)
    testImplementation(libs.junit)
}
