#include <jni.h>
#include <android/log.h>
#include <pthread.h>
#include <stdatomic.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <getopt.h>
#include <stdint.h>

#include "params.h"
#include "proxy.h"

#define LOG_TAG "OnyxDPI-Native"
#define ALOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define ALOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

extern int byedpi_main_entry(int argc, char **argv);
extern int server_fd;
extern volatile int onyx_doh_port;
extern volatile int onyx_block_quic;
extern volatile uint64_t onyx_dns_redirect_count;
extern volatile uint64_t onyx_quic_drop_count;
extern volatile int onyx_stop_requested;
extern void onyx_byedpi_request_stop(void);

#ifdef __ANDROID__
extern int optreset;
#endif

typedef struct {
    int argc;
    char **argv;
} ByeDpiArgs;

static pthread_mutex_t g_mutex = PTHREAD_MUTEX_INITIALIZER;
static pthread_t g_thread;
static int g_thread_joinable = 0;
static atomic_int g_running = 0;
static atomic_int g_exit_code = 0;

static void reset_byedpi_defaults(void) {
    memset(&params, 0, sizeof(params));
    params.await_int = 10;
    params.cache_ttl = 100800;
    params.ipv6 = 1;
    params.resolve = 1;
    params.udp = 1;
    params.max_open = 512;
    params.bfsize = 16384;
    params.baddr.in6.sin6_family = AF_INET6;
    params.laddr.in.sin_family = AF_INET;
    params.debug = 0;

    optind = 1;
    opterr = 0;
#ifdef __ANDROID__
    optreset = 1;
#endif
}

static void free_args(ByeDpiArgs *args) {
    if (!args) return;
    if (args->argv) {
        for (int i = 0; i < args->argc; i++) {
            free(args->argv[i]);
        }
        free(args->argv);
    }
    free(args);
}

static void *byedpi_thread_fn(void *arg) {
    ByeDpiArgs *args = (ByeDpiArgs *)arg;
    reset_byedpi_defaults();

    ALOGI("Starting ByeDPI engine with %d args (dohPort=%d, blockQuic=%d)",
          args->argc, onyx_doh_port, onyx_block_quic);

    int rc = byedpi_main_entry(args->argc, args->argv);
    atomic_store_explicit(&g_exit_code, rc, memory_order_release);
    atomic_store_explicit(&g_running, 0, memory_order_release);

    ALOGI("ByeDPI engine exited with code %d", rc);
    free_args(args);
    return NULL;
}

JNIEXPORT jboolean JNICALL
Java_com_onyxdpi_app_nativeengine_ByeDpiBridge_nativeStart(
        JNIEnv *env,
        jobject thiz,
        jobjectArray jargs,
        jint dohPort,
        jboolean blockQuic) {
    (void)thiz;
    pthread_mutex_lock(&g_mutex);

    if (atomic_load_explicit(&g_running, memory_order_acquire)) {
        pthread_mutex_unlock(&g_mutex);
        return JNI_TRUE;
    }

    if (g_thread_joinable) {
        pthread_join(g_thread, NULL);
        g_thread_joinable = 0;
    }

    jsize count = (*env)->GetArrayLength(env, jargs);
    ByeDpiArgs *args = (ByeDpiArgs *)calloc(1, sizeof(ByeDpiArgs));
    if (!args) {
        pthread_mutex_unlock(&g_mutex);
        return JNI_FALSE;
    }

    args->argc = count + 1;
    args->argv = (char **)calloc((size_t)(args->argc + 1), sizeof(char *));
    if (!args->argv) {
        free(args);
        pthread_mutex_unlock(&g_mutex);
        return JNI_FALSE;
    }

    args->argv[0] = strdup("onyxdpi");
    if (!args->argv[0]) {
        free_args(args);
        pthread_mutex_unlock(&g_mutex);
        return JNI_FALSE;
    }

    for (jsize i = 0; i < count; i++) {
        jstring jstr = (jstring)(*env)->GetObjectArrayElement(env, jargs, i);
        const char *utf = jstr ? (*env)->GetStringUTFChars(env, jstr, NULL) : NULL;
        args->argv[i + 1] = strdup(utf ? utf : "");
        if (utf) {
            (*env)->ReleaseStringUTFChars(env, jstr, utf);
        }
        if (jstr) {
            (*env)->DeleteLocalRef(env, jstr);
        }
        if (!args->argv[i + 1]) {
            free_args(args);
            pthread_mutex_unlock(&g_mutex);
            return JNI_FALSE;
        }
    }

    onyx_doh_port = (int)dohPort;
    onyx_block_quic = blockQuic ? 1 : 0;
    onyx_dns_redirect_count = 0;
    onyx_quic_drop_count = 0;
    onyx_stop_requested = 0;
    server_fd = -1;

    atomic_store_explicit(&g_exit_code, 0, memory_order_release);
    atomic_store_explicit(&g_running, 1, memory_order_release);

    int res = pthread_create(&g_thread, NULL, byedpi_thread_fn, args);
    if (res != 0) {
        ALOGE("pthread_create failed: %d", res);
        atomic_store_explicit(&g_running, 0, memory_order_release);
        free_args(args);
        pthread_mutex_unlock(&g_mutex);
        return JNI_FALSE;
    }

    g_thread_joinable = 1;
    pthread_mutex_unlock(&g_mutex);

    /* Wait up to 400ms for listening socket bind or immediate argument error */
    for (int attempt = 0; attempt < 40; attempt++) {
        if (server_fd >= 0) {
            return JNI_TRUE;
        }
        if (!atomic_load_explicit(&g_running, memory_order_acquire)) {
            return JNI_FALSE;
        }
        usleep(10000);
    }

    return atomic_load_explicit(&g_running, memory_order_acquire) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_onyxdpi_app_nativeengine_ByeDpiBridge_nativeStop(
        JNIEnv *env,
        jobject thiz) {
    (void)env;
    (void)thiz;
    pthread_mutex_lock(&g_mutex);

    if (!g_thread_joinable) {
        atomic_store_explicit(&g_running, 0, memory_order_release);
        pthread_mutex_unlock(&g_mutex);
        return JNI_TRUE;
    }

    onyx_byedpi_request_stop();
    int res = pthread_join(g_thread, NULL);
    g_thread_joinable = 0;
    atomic_store_explicit(&g_running, 0, memory_order_release);
    onyx_stop_requested = 0;

    pthread_mutex_unlock(&g_mutex);
    return res == 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_onyxdpi_app_nativeengine_ByeDpiBridge_nativeIsRunning(
        JNIEnv *env,
        jobject thiz) {
    (void)env;
    (void)thiz;
    return atomic_load_explicit(&g_running, memory_order_acquire) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlongArray JNICALL
Java_com_onyxdpi_app_nativeengine_ByeDpiBridge_nativeGetStats(
        JNIEnv *env,
        jobject thiz) {
    (void)thiz;
    jlong values[2];
    values[0] = (jlong)onyx_dns_redirect_count;
    values[1] = (jlong)onyx_quic_drop_count;

    jlongArray out = (*env)->NewLongArray(env, 2);
    if (out) {
        (*env)->SetLongArrayRegion(env, out, 0, 2, values);
    }
    return out;
}
