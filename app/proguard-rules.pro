# Keep Media3
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Keep data classes
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Kotlin
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
