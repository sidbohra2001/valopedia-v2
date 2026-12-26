# Preserve Kotlin/Java metadata for Gson reflection & Room
-keepattributes Signature, *Annotation*, EnclosingMethod, InnerClasses

# Keep AppWidget providers for release builds
-keep class com.valopedia.widget.** { *; }

# Keep domain models serialized by Gson in Room cache columns
-keep class com.valopedia.core.model.** { *; }

# Gson
-keep class com.google.gson.** { *; }
-keep class com.google.gson.reflect.TypeToken
-keep class * extends com.google.gson.reflect.TypeToken

# Room
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Jsoup / OkHttp / Coil optional annotations
-dontwarn org.jsoup.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
