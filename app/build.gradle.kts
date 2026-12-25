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
        versionCode = 2
        versionName = "0.2.0"

        // Aplikasi utama freespace adalah host 64-bit.
        ndk {
            abiFilters += "arm64-v8a"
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
