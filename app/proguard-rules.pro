# Reglas por defecto para release; en esta build personal la ofuscación está desactivada.
-keepattributes *Annotation*
-keepclassmembers class com.tapelog.app.data.** { *; }
-keep class kotlinx.serialization.** { *; }
