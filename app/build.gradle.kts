plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.perso.garderobe"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.perso.garderobe"
        minSdk = 26
        targetSdk = 35
        // Numéro de build : donné par GitHub à chaque compilation (voir .github/workflows/build.yml).
        // Dépôt des mises à jour : aussi donné par GitHub (sinon valeur par défaut ci-dessous).
        val buildNumber = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 3
        val updateRepo = (project.findProperty("updateRepo") as String?) ?: "zorte-ux/Garderobe"
        versionCode = buildNumber
        versionName = "build $buildNumber"
        buildConfigField("String", "UPDATE_REPO", "\"$updateRepo\"")
    }

    // Clé de debug fixe (app/debug.keystore) : toutes les compilations (PC, GitHub)
    // ont la même signature, donc les mises à jour s'installent par-dessus.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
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
        buildConfig = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
