# microG for d2vzw / Android 4.0.4

The ROM installs `GmsCore` and the legacy `GsfProxy` as system apps. The
signature-spoofing framework change lives in `frameworks/base`; no Google
bootloader, radio, or provisioning files are part of this integration.

## Selected GmsCore revision

The primary GmsCore is upstream **v0.2.29.233013**, pinned to commit
`dd8c5601f5a521fbf48a2bdcaf4b5ccc13340753` in `source/UPSTREAM_REVISION`.
This is the newest tagged release before upstream raised its minimum API to 19:
0.2.28 and 0.2.29 declare minSdk 14, while 0.3.2 declares minSdk 19. The
0.2.29 VTM release APK builds successfully with JDK 17, Gradle 8.0, AGP 8.0.2,
Android SDK platform 33, and build-tools 33.0.1. The resulting APK declares
minSdk 14 / targetSdk 29 and contains DEX 035, which the ICS Dalvik runtime
supports. It retains GmsCore authentication, device check-in/registration, and
MCS/GCM implementations.

The newer 0.2.29 network engine is not directly usable as CM9's system provider:
its service exports Android's v2/v3 provider actions, while ICS binds the legacy
`com.google.android.location.NetworkLocationProvider` action and `ILocationProvider`
binder. Its upstream online service also still points at Mozilla's retired
Ichnaea endpoint. Rather than lower the API of 0.3.x and drag its API-19
AndroidX dependencies onto ICS, Kousaka keeps the CM9-native
`KousakaNetworkLocation` service and updates its backend to BeaconDB. It reports
through CM9's original network provider interface, scans Wi-Fi, and uses
GmsCore's Conscrypt for TLS 1.2. BeaconDB's current endpoint rejects CDMA cell
records, so this provider omits them to avoid invalidating otherwise usable
Wi-Fi observations. It leaves the backend's coarse IP fallback enabled when
Wi-Fi observations are insufficient. Precise CDMA-only lookup needs a backend
that supports CDMA and has suitable coverage. This provider has not yet been
runtime-verified on the handset in this build iteration.

The GmsCore snapshot includes two Kousaka compatibility adjustments:

* Use `Build.CPU_ABI` to load Conscrypt on API 14; access
  `ApplicationInfo.primaryCpuAbi` only on API 21 and later. The companion
  provider APK bundles the matching Conscrypt JNI library.
* Declare `android.permission.STATUS_BAR` and report MCS internet condition
  100 after GCM login, then 0 when MCS tears down. CM9's ICS
  `ConnectivityService` turns the hint into `EXTRA_INET_CONDITION`, and
  SystemUI selects its native orange `*_fully` network assets above 50.
  Reflection avoids a compile-time dependency on the hidden method.

The previous 0.2.27.223616 source snapshot is preserved in
`fallback-0.2.27/source`; 0.2.15.204713 remains available in
`fallback-0.2.15/source`. Upstream 0.2.27's UnifiedNlp backend interface is not
used as the system-provider contract here; CM9 requires the separate API-14
provider service described in `networklocation/README.md`.

## Building GmsCore

For the selected 0.2.29 source, install Android SDK platform 33 and build-tools
33.0.1, and use JDK 17:

```sh
ANDROID_SDK_ROOT=/path/to/android-sdk \
JAVA_HOME=/path/to/jdk-17 \
  device/samsung/d2vzw/scripts/build-microg-gmscore.sh 0.2.29
```

From an Android source checkout, the same script can rebuild the preserved
0.2.27 or 0.2.15 source with SDK 31, build-tools 33.0.0, and JDK 11. It builds the VTM variant and places the
unsigned APK at `prebuilt/GmsCore.apk`; the Android ROM build signs it with the
platform key through `device/samsung/d2vzw/Android.mk`.

## GsfProxy

GsfProxy v0.1.0 (upstream tag commit `2fb4385`) is included as source and built
with CM9's native Android make system. It remains necessary for older clients
that send the legacy `com.google.android.c2dm.intent.REGISTER` action through
`com.google.android.gsf`. GsfProxy forwards those requests to GmsCore. Its
manifest declares minSdk 10; the app uses only the legacy service/intent APIs.
Its `xxhdpi` and `xxxhdpi` launcher art was omitted from the device-specific
source copy because d2vzw is an xhdpi device and CM9's resource compiler
predates those density qualifiers.

## Signature spoofing

The framework defines `android.permission.FAKE_PACKAGE_SIGNATURE` as
`signatureOrSystem`. For `GET_SIGNATURES` queries, PackageParser substitutes
the `fake-signature` metadata only when the package is a system app and has
requested that permission. This makes microG report Google's expected
certificate while preventing downloaded applications from using the
mechanism. GmsCore is installed in `/system/app` and requests the permission.

## Preserved ICS functionality

The package-manager spoofing patch is restricted to the legacy
`PackageInfo.signatures` API used by this Android 4.0.4 build. No newer Android
signature API or newer location/provider model is backported.
