# ==============================================================================
# OpenMonetis Android — R8 / ProGuard Rules (Release v1.0)
# ==============================================================================

-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable
-dontnote kotlinx.serialization.AnnotationsKt

# --- kotlinx.serialization ---
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.openmonetis.**$$serializer { *; }
-keepclassmembers class com.openmonetis.** {
    *** Companion;
}
-keepclasseswithmembers class com.openmonetis.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.openmonetis.core.model.** { *; }
-keep class com.openmonetis.core.network.** { *; }

# --- Ktor Client (CIO) & Kotlin Coroutines ---
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
-dontwarn javax.naming.**
-dontwarn javax.net.ssl.**

# --- Room Database ---
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *
-dontwarn androidx.room.paging.**

# --- Koin DI ---
-keep class org.koin.** { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# --- Glance AppWidget & WorkManager ---
-keep class com.openmonetis.android.widget.** { *; }
-keep class com.openmonetis.android.work.** { *; }
-keep class com.openmonetis.feature.companion.** { *; }
-keep class * extends androidx.work.CoroutineWorker {
    <init>(android.content.Context, androidx.work.WorkerParameters);
}

# --- CameraX & ZXing (QR Pairing) ---
-keep class androidx.camera.** { *; }
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# --- Security: Strip verbose/debug logs in release builds ---
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
