# Keep kotlinx.serialization routes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.sculptflow.app.**$$serializer { *; }
-keepclassmembers class com.sculptflow.app.** { *** Companion; }
-keepclasseswithmembers class com.sculptflow.app.** { kotlinx.serialization.KSerializer serializer(...); }
