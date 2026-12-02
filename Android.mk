LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := KousakaStore
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := store/KousakaStore.apk
LOCAL_MODULE_CLASS := APPS
LOCAL_MODULE_SUFFIX := $(COMMON_ANDROID_PACKAGE_SUFFIX)
# CM9's prebuilt APK rule always re-runs zipalign, stripping v2/v3 signatures.
# This APK was aligned before signing. Retain its bytes and OTA certificate metadata.
include $(BUILD_SYSTEM)/base_rules.mk
PACKAGES.$(LOCAL_MODULE).CERTIFICATE := PRESIGNED
PACKAGES += $(LOCAL_MODULE)
$(LOCAL_BUILT_MODULE): $(LOCAL_PATH)/$(LOCAL_SRC_FILES) | $(ACP)
	$(copy-file-to-target)

include $(CLEAR_VARS)
LOCAL_MODULE := GmsCore
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := microg/prebuilt/GmsCore.apk
LOCAL_MODULE_CLASS := APPS
LOCAL_MODULE_SUFFIX := $(COMMON_ANDROID_PACKAGE_SUFFIX)
LOCAL_CERTIFICATE := platform
include $(BUILD_PREBUILT)

include $(CLEAR_VARS)
LOCAL_MODULE := MicroGCompanion
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := microg/companion/prebuilt/Companion.apk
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

include $(CLEAR_VARS)
LOCAL_PACKAGE_NAME := KousakaNetworkLocation
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := $(call all-java-files-under,microg/networklocation/src)
LOCAL_RESOURCE_DIR := $(LOCAL_PATH)/microg/networklocation/res
LOCAL_MANIFEST_FILE := microg/networklocation/AndroidManifest.xml
LOCAL_JAVA_LIBRARIES := com.android.location.provider
LOCAL_REQUIRED_MODULES := com.android.location.provider.xml
LOCAL_JNI_SHARED_LIBRARIES := libconscrypt_gmscore_jni
LOCAL_MULTILIB := 32
LOCAL_PROGUARD_ENABLED := disabled
LOCAL_CERTIFICATE := platform
include $(BUILD_PACKAGE)

include $(CLEAR_VARS)
LOCAL_MODULE := libconscrypt_gmscore_jni
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := microg/networklocation/lib/libconscrypt_gmscore_jni.so
LOCAL_MODULE_CLASS := SHARED_LIBRARIES
LOCAL_MODULE_SUFFIX := .so
LOCAL_MULTILIB := 32
include $(BUILD_PREBUILT)
