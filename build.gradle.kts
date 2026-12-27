// Top-level build file. Clean-room Android client inspired by
// zrok (https://github.com/openziti/zrok), (c) NetFoundry, Apache-2.0.
plugins {
    // AGP 9: matches zrok-kotlin-sdk v0.3.0 (ziti-android 0.36.0 requires
    // compileSdk 37 and the SDK is built with AGP 9.3.1 / Gradle 9.5).
    id("com.android.application") version "9.3.1" apply false
    // AGP 9 embeds its own Kotlin compiler; putting KGP 2.4.21 on the root
    // classpath upgrades it (same as zrok-kotlin-sdk), so the app can read
    // the SDK's Kotlin 2.4 metadata. The standalone android plugin is not
    // applied (see the AGP 9 migration notes).
    id("org.jetbrains.kotlin.jvm") version "2.4.21" apply false
}
