# zrok-kotlin-sdk: keep generated API models (SdkShapes reads them reflectively)
-keep class io.zrok.** { *; }
-keep class org.openziti.** { *; }
-keep class io.github.aldan9610.** { *; }

# OpenZiti ships optional security providers
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn okhttp3.internal.platform.**
