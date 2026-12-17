# Add project specific ProGuard rules here.
# Keep Firestore model classes used via reflection
-keepclassmembers class com.example.data.model.** {
    <fields>;
    <init>(...);
}

# Keep @Keep annotated symbols
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * {*;}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <fields>;
}

# Keep Kotlin Serialization routes & descriptors
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.example.ui.SomnaTabRoute** { *; }
-keepclassmembers class kotlinx.serialization.json.** { *; }

# Keep Jetpack Credential Manager & Google Identity reflection classes
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep Health Connect client classes
-keep class androidx.health.connect.client.** { *; }

# Strip verbose, debug, info, and warning logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}
