plugins {
    id("com.android.application")
    kotlin("android")
}

android {
    namespace = "com.terralegacy.game"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.terralegacy.game"
        minSdk = 24
        targetSdk = 34
        versionCode = 14
        versionName = "1.2"
    }

    buildFeatures {
        buildConfig = true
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
}

dependencies {
    implementation(project(":core"))
    implementation("androidx.core:core-ktx:1.13.1")
}
