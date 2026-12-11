# Preserve JNI bridge classes and native methods for libonyxdpi.so & libhev-socks5-tunnel.so
-keep class com.onyxdpi.app.nativeengine.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
