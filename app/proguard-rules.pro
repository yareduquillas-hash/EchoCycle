-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.echocycle.app.model.**$$serializer { *; }
-keepclassmembers class com.echocycle.app.model.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.echocycle.app.data.**$$serializer { *; }
-keepclassmembers class com.echocycle.app.data.** {
    *** Companion;
}
