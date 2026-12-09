-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
