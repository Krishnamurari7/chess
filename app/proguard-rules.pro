# ChessArena365 ProGuard / R8 release keep rules
# Keep Firebase Firestore DTO models & Room database entities for safe release builds
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.data.remote.** { *; }
-keep class com.example.data.local.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
