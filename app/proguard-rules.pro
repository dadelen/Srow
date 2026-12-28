# ProGuard / R8 rules for Everthing (有物)

# Kotlinx Serialization (BackupPayload & Room entities)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.dalean.everthing.data.model.**$$serializer { *; }
-keep,includedescriptorclasses class com.dalean.everthing.data.storage.**$$serializer { *; }
-keepclassmembers class com.dalean.everthing.data.model.** {
    *** Companion;
}
-keepclassmembers class com.dalean.everthing.data.storage.** {
    *** Companion;
}
-keep class com.dalean.everthing.data.model.** { *; }
-keep class com.dalean.everthing.data.storage.BackupPayload { *; }
-keep class com.dalean.everthing.data.storage.BackupSettings { *; }

# Glance Widgets & ActionCallbacks & WorkManager & BroadcastReceiver
-keep class com.dalean.everthing.widget.** { *; }

# ML Kit Chinese Text Recognition (bundled offline model)
-dontwarn com.google.mlkit.**
-keep class com.google.mlkit.** { *; }
