# Keep Kotlinx Serialization classes used by Supabase DTOs
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.inventory.stockpulse.data.model.**$$serializer { *; }
-keepclassmembers class com.inventory.stockpulse.data.model.** { *** Companion; }
-keepclasseswithmembers class com.inventory.stockpulse.data.model.** { kotlinx.serialization.KSerializer serializer(...); }
