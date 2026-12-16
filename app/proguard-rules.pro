# TZ Marker ProGuard / R8 Rules
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlinx Serialization
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.tzerone.tzmarker.**$$serializer { *; }
-keepclassmembers class com.tzerone.tzmarker.** {
    *** Companion;
}
-keepclasseswithmembers class com.tzerone.tzmarker.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Service, TileService, and BroadcastReceivers
-keep public class * extends android.app.Service
-keep public class * extends android.service.quicksettings.TileService
-keep public class * extends android.content.BroadcastReceiver

# Keep DataStore Preferences & Coroutines
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-dontwarn java.lang.instrument.ClassFileTransformer
-dontwarn sun.misc.SignalHandler
-dontwarn java.lang.instrument.Instrumentation
-dontwarn sun.misc.Signal
