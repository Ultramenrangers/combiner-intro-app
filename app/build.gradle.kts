plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.combinerintro"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.combinerintro"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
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
    implementation("androidx.documentfile:documentfile:1.1.0")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui:1.6.8")
    implementation("androidx.compose.material3:material3:1.2.1")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.compose.ui:ui-tooling-preview:1.6.8")
    debugImplementation("androidx.compose.ui:ui-tooling:1.6.8")

    // FFmpeg-Kit: repo aslinya (arthenica) sudah diarsipkan/berhenti update per awal 2025,
    // tapi rilis terakhirnya ("full-gpl" atau "full") masih bisa dipakai untuk proyek pribadi.
    // Kalau versi ini sudah tidak ada di Maven Central saat kamu build, cari fork aktif
    // pengganti "ffmpeg-kit" di GitHub (banyak yang meneruskan proyeknya).
    implementation("dev.ffmpegkit-maintained:ffmpeg-kit-full-gpl:6.0.3")
    implementation("com.arthenica:smart-exception-java:0.2.1")
    implementation("com.arthenica:smart-exception-java:0.2.1")
}
