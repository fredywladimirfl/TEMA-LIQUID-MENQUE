# Add project specific ProGuard rules here.
# Moshi & Retrofit keep rules for safe R8 optimization
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep @com.squareup.moshi.JsonClass class * {
    *;
}
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn retrofit2.**

# Preserve WorkManager worker constructors and cached model classes for release builds
-keep class com.example.hardware.AlertMonitorWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.example.hardware.ZelloNotificationListenerService { *; }
-keep class com.example.widget.** { *; }
-keep class com.example.model.** { *; }
-keep class com.example.data.local.** { *; }
-keep class com.example.data.remote.** { *; }
-keepattributes kotlin.Metadata
