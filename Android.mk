LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := GmsCore
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := microg/prebuilt/GmsCore.apk
LOCAL_MODULE_CLASS := APPS
LOCAL_MODULE_SUFFIX := $(COMMON_ANDROID_PACKAGE_SUFFIX)
LOCAL_CERTIFICATE := platform
include $(BUILD_PREBUILT)

include $(CLEAR_VARS)
LOCAL_PACKAGE_NAME := GsfProxy
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := $(call all-java-files-under,microg/gsfproxy/services-framework-proxy/src/main/java)
LOCAL_RESOURCE_DIR := $(LOCAL_PATH)/microg/gsfproxy/services-framework-proxy/src/main/res
LOCAL_MANIFEST_FILE := microg/gsfproxy/services-framework-proxy/src/main/AndroidManifest.xml
LOCAL_CERTIFICATE := platform
include $(BUILD_PACKAGE)
