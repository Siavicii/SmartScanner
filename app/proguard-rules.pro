# WireGuard tunnel library uses JNI (GoBackend native methods); R8 must not
# rename/strip its classes or the tunnel silently fails in release builds.
-keep class com.wireguard.** { *; }
-keep interface com.wireguard.** { *; }
-dontwarn com.wireguard.**
