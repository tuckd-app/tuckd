# Add project specific ProGuard rules here.

# Keep Supabase / Ktor serialization
-keep class kotlinx.serialization.** { *; }
-keepnames class kotlinx.serialization.internal.** { *; }

# Keep data models for Gson / Supabase serialization
-keep class app.tuckd.data.model.** { *; }
-keep class app.tuckd.data.local.entities.** { *; }

# Google Play Billing
-keep class com.android.billingclient.** { *; }

# Hilt
-dontwarn dagger.hilt.**

# Ktor
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
