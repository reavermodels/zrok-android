plugins {
    id("com.android.application")
    // Compose compiler plugin, version aligned with the Kotlin embedded in
    // AGP 9.3.1 (same as zrok-kotlin-sdk v0.3.0).
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"
}

android {
    namespace = "io.zrok.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.zrok.android"
        minSdk = 26
        targetSdk = 34
        versionCode = 3
        versionName = "0.2.0"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            // v0.1.1 shipped R8-off and debug-signed so the APK installs directly.
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        // Java 21: zrok-kotlin-sdk v0.3.0 is compiled with bytecode Java 21
        // (ziti-jvm 0.36.0 requirement); AGP/D8 desugars it for minSdk 26.
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures { compose = true }
    packaging {
        // ziti 0.36.0 deps (bouncycastle, jakarta.annotation, ...) ship
        // duplicate META-INF licenses; same fix as the zrok-kotlin-sdk sample.
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/LICENSE.md",
                "META-INF/LICENSE-notice.md",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE.md",
                "META-INF/NOTICE.txt",
                "META-INF/DEPENDENCIES",
            )
        }
    }
}

dependencies {
    // zrok Kotlin SDK: REST client (zrok-api) + business logic (zrok-core)
    // + Android encrypted state (zrok-android), from JitPack.
    implementation("com.github.reavermodels.zrok-kotlin-sdk:zrok-android:v0.3.0")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")

    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
