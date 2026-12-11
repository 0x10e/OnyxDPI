package com.onyxdpi.app.nativeengine

/**
 * JNI bridge for libhev-socks5-tunnel.so (lwIP userspace TUN-to-SOCKS5 engine).
 * Native method names are bound dynamically by hev-jni.c using PKGNAME/CLSNAME.
 */
object HevTunnelBridge {
    init {
        System.loadLibrary("hev-socks5-tunnel")
    }

    @JvmStatic
    external fun TProxyStartService(configPath: String, fd: Int): Boolean

    @JvmStatic
    external fun TProxyStopService(): Boolean

    @JvmStatic
    external fun TProxyIsRunning(): Boolean

    @JvmStatic
    external fun TProxyGetStats(): LongArray
}
