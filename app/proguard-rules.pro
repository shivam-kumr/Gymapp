# Keep kotlinx.serialization routes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.sculptflow.app.**$$serializer { *; }
-keepclassmembers class com.sculptflow.app.** { *** Companion; }
-keepclasseswithmembers class com.sculptflow.app.** { kotlinx.serialization.KSerializer serializer(...); }

# WorkManager creates input mergers by class name. R8 full mode keeps the class but strips its
# constructor, so every Glance session fails and the Today widget stays on its loading spinner.
-keep class * extends androidx.work.InputMerger { <init>(); }

# Defensive keep rules for R8 full mode with Room, Glance and Health Connect.
-keep class androidx.health.connect.client.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver
