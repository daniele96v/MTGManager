# MTGManager Release R8 / ProGuard Rules

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.mtgmanager.**$$serializer { *; }
-keepclassmembers class com.mtgmanager.** {
    *** Companion;
}
-keepclasseswithmembers class com.mtgmanager.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Ktor / OkHttp
-dontwarn io.ktor.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.slf4j.**

# SQLDelight
-keep class com.mtgmanager.core.database.** { *; }

# Jackson streaming (Scryfall / MTGJSON bulk parser)
-dontwarn com.fasterxml.jackson.**
-keep class com.fasterxml.jackson.core.** { *; }

# WorkManager background sync worker
-keep class com.mtgmanager.core.sync.CatalogSyncWorker { *; }

# ML Kit & CameraX
-dontwarn com.google.mlkit.**
-dontwarn androidx.camera.**
