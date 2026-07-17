# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in the SDK tools.

# ── Room ──────────────────────────────────────────────────────
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# ── ML Kit ────────────────────────────────────────────────────
-keep class com.google.mlkit.** { *; }

# ── Kotlin ────────────────────────────────────────────────────
-keepattributes *Annotation*
-keep class kotlin.** { *; }
-keep class kotlin.Metadata { *; }

# ── General ───────────────────────────────────────────────────
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod
