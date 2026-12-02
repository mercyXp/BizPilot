# Supabase / Ktor / Serialization
-keep class io.github.jan.supabase.** { *; }
-keep class io.ktor.** { *; }
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.inventra.android.data.remote.**$$serializer { *; }
-keepclassmembers class com.inventra.android.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class com.inventra.android.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn io.ktor.**
-dontwarn kotlinx.serialization.**
-dontwarn java.awt.**
-dontwarn javax.naming.**

# Keep Room entities & DAOs
-keep class com.inventra.android.data.local.entity.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
