plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "space.airsilo.chalchitra"
    compileSdk = 36

    defaultConfig {
        applicationId = "space.airsilo.chalchitra"
        minSdk = 34 // Android 14+
        targetSdk = 35
        versionCode = 24
        versionName = "1.3.0"

        vectorDrawables {
            useSupportLibrary = false
        }
    }

    // Per-ABI APKs keep download & install size minimal for low-end devices.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Replace with your own release signingConfig before distributing on stores.
            signingConfig = signingConfigs.getByName("debug")
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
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

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/*.kotlin_module"
            )
        }
        jniLibs {
            // Required for reliable libmpv.so extraction on older budget devices / 16KB safety.
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    // Prebuilt libmpv engine (bundles libmpv.so + FFmpeg + libass + dav1d).
    implementation(libs.libmpv)

    // Media3 / ExoPlayer native Android hardware-overlay backend + FFmpeg audio extension (AC3/EAC3/DTS/TrueHD/OPUS).
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.jellyfin.media3.ffmpeg)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
