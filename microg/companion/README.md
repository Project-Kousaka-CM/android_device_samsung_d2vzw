# microG Companion for Android 4.0.4

This device ships the upstream microG FakeStore v0.2.1 as microG Companion.
It provides the `com.android.vending` package and the legacy licensing and
install-referrer services. Its launcher handoff opens microG Settings. It is a
store identity and compatibility component, not an app catalog or downloader.

The source bundle is the complete archived `microg/FakeStore` repository at
tag `v0.2.1`, commit `133090a90ca4db236d292890f0506ceddf9f2fd3`. It declares
minSdk 9 and targetSdk 29. The APK is built locally, then Android's platform
build signs it as a system app; this is required for the ICS signature-spoofing
permission. The source and build script are in this tree so no external APK is
needed.

Build it with Android SDK platform 30, build-tools 30.0.3, and JDK 17:

```sh
ANDROID_SDK_ROOT=/path/to/android-sdk \
JAVA_HOME=/path/to/jdk-17 \
  device/samsung/d2vzw/scripts/build-microg-companion.sh
```

This is the minimal ICS-compatible Companion. It intentionally preserves the
small FakeStore behavior rather than bringing the modern Compose-based vending
app and its AndroidX dependency set back to API 15.
