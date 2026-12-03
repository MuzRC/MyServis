# --- Room & Model Data ---
-keep class com.muzrc.myservis.data.local.** { *; }
-keep class com.muzrc.myservis.data.remote.** { *; }
-keep class com.muzrc.myservis.data.cloud.** { *; }
-keep class com.muzrc.myservis.updater.** { *; }
-keep class com.muzrc.myservis.data.export.** { *; }

# --- Gson ---
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
-keep class * extends com.google.gson.TypeAdapter
-keep class * extends com.google.gson.InstanceCreator
-keep class * extends com.google.gson.JsonSerializer
-keep class * extends com.google.gson.JsonDeserializer
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# --- OkHttp ---
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- Security Crypto / Tink ---
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**
-dontwarn java.lang.SafeVarargs

# --- Google Play Services Auth ---
-keep class com.google.android.gms.auth.** { *; }
-dontwarn com.google.android.gms.**

# --- WorkManager ---
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.CoroutineWorker
-keep class * extends androidx.work.InputMerger
