# Supabase / Ktor
-keep class io.github.jan.supabase.** { *; }
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn kotlinx.serialization.**

# Keep Room entities
-keep class com.bizpilot.android.data.local.entity.** { *; }
