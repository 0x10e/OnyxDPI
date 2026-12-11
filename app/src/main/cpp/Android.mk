ROOT_CPP_PATH := $(call my-dir)
HEV_TOP_PATH := $(ROOT_CPP_PATH)/third_party/hev-socks5-tunnel
BYEDPI_TOP_PATH := $(ROOT_CPP_PATH)/third_party/byedpi

# 1. Static dependencies of hev-socks5-tunnel
ifeq ($(filter $(modules-get-list),yaml),)
    include $(HEV_TOP_PATH)/third-part/yaml/Android.mk
endif
ifeq ($(filter $(modules-get-list),lwip),)
    include $(HEV_TOP_PATH)/third-part/lwip/Android.mk
endif
ifeq ($(filter $(modules-get-list),hev-task-system),)
    ENABLE_MEMALLOC_SLICE := 0
    include $(HEV_TOP_PATH)/third-part/hev-task-system/Android.mk
endif

# 2. hev-socks5-tunnel shared library bound to com.onyxdpi.app.nativeengine.HevTunnelBridge
LOCAL_PATH := $(HEV_TOP_PATH)
SRCDIR := $(LOCAL_PATH)/src
REV_ID := 2.21.0
include $(LOCAL_PATH)/build.mk

HEV_SOCKS5_TUNNEL_SRC := $(patsubst $(SRCDIR)/%,src/%,$(SRCFILES))
HEV_SOCKS5_TUNNEL_INCLUDES := \
    $(LOCAL_PATH)/src \
    $(LOCAL_PATH)/src/misc \
    $(LOCAL_PATH)/src/core/include \
    $(LOCAL_PATH)/third-part/yaml/include \
    $(LOCAL_PATH)/third-part/lwip/src/include \
    $(LOCAL_PATH)/third-part/lwip/src/ports/include \
    $(LOCAL_PATH)/third-part/hev-task-system/include

include $(CLEAR_VARS)
LOCAL_MODULE := hev-socks5-tunnel
LOCAL_SRC_FILES := $(HEV_SOCKS5_TUNNEL_SRC)
LOCAL_C_INCLUDES := $(HEV_SOCKS5_TUNNEL_INCLUDES)
LOCAL_CFLAGS += \
    -DFD_SET_DEFINED \
    -DSOCKLEN_T_DEFINED \
    -DENABLE_LIBRARY \
    -DPKGNAME=com/onyxdpi/app/nativeengine \
    -DCLSNAME=HevTunnelBridge \
    -fno-stack-clash-protection \
    $(VERSION_CFLAGS)
ifeq ($(TARGET_ARCH_ABI),armeabi-v7a)
LOCAL_CFLAGS += -mfpu=neon
endif
LOCAL_STATIC_LIBRARIES := yaml lwip hev-task-system
LOCAL_LDFLAGS += \
    -Wl,-z,max-page-size=16384 \
    -Wl,-z,common-page-size=16384
include $(BUILD_SHARED_LIBRARY)

# 3. OnyxDPI native ByeDPI engine + JNI bridge (libonyxdpi.so)
LOCAL_PATH := $(ROOT_CPP_PATH)
include $(CLEAR_VARS)
LOCAL_MODULE := onyxdpi
LOCAL_SRC_FILES := \
    onyxdpi_jni.c \
    third_party/byedpi/packets.c \
    third_party/byedpi/main.c \
    third_party/byedpi/conev.c \
    third_party/byedpi/proxy.c \
    third_party/byedpi/desync.c \
    third_party/byedpi/mpool.c \
    third_party/byedpi/extend.c
LOCAL_C_INCLUDES := $(BYEDPI_TOP_PATH)
LOCAL_CFLAGS += \
    -DANDROID \
    -D_DEFAULT_SOURCE \
    -Dmain=byedpi_main_entry \
    -std=c99 \
    -O2 \
    -Wno-unused \
    -Wno-unused-parameter \
    -Wno-sign-compare \
    -Wno-pointer-sign
LOCAL_LDLIBS := -llog
LOCAL_LDFLAGS += \
    -Wl,-z,max-page-size=16384 \
    -Wl,-z,common-page-size=16384
include $(BUILD_SHARED_LIBRARY)
