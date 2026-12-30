# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep Compose runtime classes
-keep class androidx.compose.** { *; }
-keepclassmembers class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# Keep Material3 classes
-keep class androidx.compose.material3.** { *; }

# Keep Kotlin Metadata für Data Classes
-keepclassmembers class ** {
    @androidx.compose.runtime.Composable <methods>;
}

# Keep ViewModel
-keep class androidx.lifecycle.** { *; }

# Keep data classes (werden per Reflection serialisiert)
-keepclassmembers class com.trainingsapp.data.** {
    <fields>;
    <methods>;
}

# Keep enum classes
-keepclassmembers enum ** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# General Android Keep Rules
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider
