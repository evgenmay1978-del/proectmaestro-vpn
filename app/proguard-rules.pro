# MaestroVPN-TV R8 / ProGuard keep rules
# Conservative ruleset: preserves all JNI bridges, Go/Rust callbacks, serialization,
# Room database entities, Android services/receivers, reflection hooks, and stack traces.

-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable

# 1. sing-box / gomobile JNI bridge (libbox.so) and all Kotlin callbacks invoked from Go
-keep class io.nekohasekai.libbox.** { *; }
-keep class go.** { *; }
-keep class * implements io.nekohasekai.libbox.** { *; }
-keep class com.maestrovpn.tv.bg.** { *; }
-keep class com.maestrovpn.tv.utils.CommandClient** { *; }
-keep class com.maestrovpn.tv.utils.CommandTarget** { *; }

# 2. AIVPN Rust JNI bridge (libaivpn_core.so requires exact com.aivpn.client.AivpnJni symbol names)
-keep class com.aivpn.client.AivpnJni { *; }
-keep class com.maestrovpn.tv.aivpn.** { *; }

# 3. Whitelist / SubXhttp / OTA / Vendor / Subscription runtime classes
-keep class com.maestrovpn.tv.whitelist.** { *; }
-keep class com.maestrovpn.tv.update.** { *; }
-keep class com.maestrovpn.tv.vendor.** { *; }

# 4. Kotlinx Serialization (@Serializable models, serializers, Companions)
-keep,includedescriptorclasses class com.maestrovpn.tv.**$$serializer { *; }
-keepclassmembers class com.maestrovpn.tv.** {
    *** Companion;
}
-keepclasseswithmembers class com.maestrovpn.tv.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class * { *; }

# 5. Room database, Parcelize models, and preferences
-keep class com.maestrovpn.tv.database.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# 6. Shizuku, libsu, and AIDL Binder interfaces
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-keep class com.topjohnwu.superuser.** { *; }
-keep class * implements android.os.IInterface { *; }
-keep class com.maestrovpn.tv.aidl.** { *; }

# 7. Native methods must never be stripped or renamed
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# 8. Keep Android framework reflection targets & enum values
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# 9. Suppress harmless missing-class warnings from desktop/optional deps (smali/guava/markwon)
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.checkerframework.**
-dontwarn java.lang.invoke.MethodHandle
