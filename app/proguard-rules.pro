# Preserve kotlinx.serialization metadata and generated serializers for domain models
-keepattributes *Annotation*, InnerClasses, RuntimeVisibleAnnotations, AnnotationDefault
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep @kotlinx.serialization.Serializable class com.ember.streaks.domain.model.** { *; }
-keepclassmembers class com.ember.streaks.domain.model.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.ember.streaks.domain.model.**$* {
    kotlinx.serialization.KSerializer serializer(...);
    static *** INSTANCE;
}
-keepclassmembers,includedescriptorclasses class com.ember.streaks.domain.model.**$$serializer {
    *;
}
-keepclassmembers enum com.ember.streaks.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
