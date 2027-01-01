plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.chaquo.python")
}

android {
    namespace = "com.councilcj.pygamespike"
    compileSdk = 34
    // r27d: the NDK Chaquopy 17.0.0's build-wheel tool pins; SDL2 and the wheel must use the same one.
    ndkVersion = "27.3.13750724"

    defaultConfig {
        applicationId = "com.councilcj.pygamespike"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.4.1"

        // Chaquopy 17 + PEP 738 wheels are 64-bit only; Pixel 7 Pro is arm64.
        ndk { abiFilters += "arm64-v8a" }
        externalNativeBuild { cmake { arguments += listOf("-DANDROID_STL=none") } }
    }

    signingConfigs {
        // Shared TEST key (public password): keeps the signature stable so builds update over each other.
        create("shared") {
            storeFile = file("keystore/shared-debug.p12"); storePassword = "android"
            keyAlias = "androiddebugkey"; keyPassword = "android"; storeType = "pkcs12"
        }
        // Your private release key, supplied by CI secrets (KEYSTORE_BASE64 etc.). Never committed.
        val ks = System.getenv("KEYSTORE_FILE")
        if (ks != null && file(ks).exists()) {
            create("releaseKey") {
                storeFile = file(ks); storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS"); keyPassword = System.getenv("KEY_PASSWORD"); storeType = "pkcs12"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("releaseKey") ?: signingConfigs.getByName("shared")
        }
        debug { signingConfig = signingConfigs.getByName("shared") }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    packaging {
        // SDL dlopen()s libpymain.so by path under nativeLibraryDir, so libs must be extracted.
        jniLibs { useLegacyPackaging = true }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

chaquopy {
    defaultConfig {
        version = "3.12"
        // Chaquopy 17 requires the build Python to match major.minor of the app Python.
        // Override with: ./gradlew assembleDebug -PbuildPython=/path/to/python3.12
        buildPython(providers.gradleProperty("buildPython").getOrElse("python3.12"))
        pip {
            // The custom pygame-ce wheel lands here (see wheel/README.md).
            options("--find-links", "${projectDir}/wheelhouse")
            install("pygame-ce==2.5.2")
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation-layout")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material") // Material 2, used in low-end mode
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.lifecycle:lifecycle-runtime:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.savedstate:savedstate:1.2.1")
    implementation("androidx.core:core-ktx:1.13.1")
    // Installs the baseline profiles that Compose and AndroidX ship inside their libraries (faster startup and scrolling).
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
}
