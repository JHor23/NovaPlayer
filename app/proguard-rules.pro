# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Strip verbose and debug log calls in R8 release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}

# Keep RoomDatabase subclasses referenced by generated _Impl factories
-keep class * extends androidx.room.RoomDatabase

