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
        versionCode = 6
        versionName = "1.2"
    }

    buildFeatures {
        buildConfig = true
    }

    // Signature OTA stable : si KEYSTORE_PATH est défini (CI via secrets), le build debug
    // est signé avec cette clé, ce qui permet les mises à jour in-app d'une version à l'autre.
    signingConfigs {
        create("ota") {
            val ksPath = System.getenv("KEYSTORE_PATH")
            if (ksPath != null) {
                storeFile = file(ksPath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (System.getenv("KEYSTORE_PATH") != null) {
                signingConfig = signingConfigs.getByName("ota")
            }
        }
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
