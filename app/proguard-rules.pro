# MotoRoot application classes
-keep class com.motoroot.** { *; }

# Stellar / Shizuku / hidden API (Binder, reflection, AIDL)
-keep class roro.stellar.** { *; }
-keep class moe.shizuku.** { *; }
-keep class rikka.shizuku.** { *; }
-keep class rikka.hidden.** { *; }
-keep interface roro.stellar.** { *; }
-keep interface moe.shizuku.** { *; }
-keep interface rikka.shizuku.** { *; }
-keep interface rikka.hidden.** { *; }

# COUI Compose components
-keep class com.itos.coui.** { *; }

# Keep annotations and generic signatures used by Compose/Serialization
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn org.jetbrains.annotations.**
