plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.freespace"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.freespace"
        minSdk = 24
        // Dipin rendah demi kompatibilitas hidden API engine virtualisasi.
        targetSdk = 28
        versionCode = 12
        versionName = "0.6.1"

        // Aplikasi utama freespace adalah host 64-bit.
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    // Build release bertanda tangan kunci resmi freespace (dari CI secrets),
    // bukan debug key, agar tidak terdeteksi sebagai risk app.
    val keystorePath = System.getenv("FREESPACE_KEYSTORE_PATH")
    signingConfigs {
        if (!keystorePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(keystorePath)
                storeType = "PKCS12"
                storePassword = System.getenv("FREESPACE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("FREESPACE_KEY_ALIAS") ?: "freespace"
                keyPassword = System.getenv("FREESPACE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (!keystorePath.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    lint {
        // targetSdk sengaja dipin 28 demi kompatibilitas hidden API engine.
        disable += "ExpiredTargetSdkVersion"
    }
    buildFeatures {
        compose = true
    }
    packaging {
        jniLibs {
            // Engine virtualisasi membutuhkan native library terekstrak.
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(project(":core-engine"))
    implementation(project(":Bcore"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
}
