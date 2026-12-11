package com.onyxdpi.app.nativeengine

/**
 * JNI bridge for libonyxdpi.so (ByeDPI C core + DNS/QUIC interception hooks).
 */
object ByeDpiBridge {
    init {
        System.loadLibrary("onyxdpi")
    }

    external fun nativeStart(args: Array<String>, dohPort: Int, blockQuic: Boolean): Boolean
    external fun nativeStop(): Boolean
    external fun nativeIsRunning(): Boolean
    external fun nativeGetStats(): LongArray
}
