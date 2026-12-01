# microG for d2vzw / Android 4.0.4

The ROM installs `GmsCore` and the legacy `GsfProxy` as system apps. The
signature-spoofing framework change lives in `frameworks/base`; no Google
bootloader, radio, or provisioning files are part of this integration.

## Selected GmsCore revision

The primary GmsCore remains upstream **v0.2.27.223616**, based on commit
`0284918`. I built current upstream **v0.3.18.252432** (commit
`f686900c68aa84d1605b52304f6615f3593c6f50`) successfully on the host with
JDK 17, AGP 8.13.2, and SDK 35. Its current online-location client uses
BeaconDB, but the app declares minSdk 19 and its location services expose only
the newer v2/v3 Android provider actions, which CM9's API-14 LocationManager
does not bind. I lowered its minSdk in a throwaway source checkout and replaced
WebKit 1.10 with 1.4; manifest processing then exposed additional API-19
dependencies (`androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0` and
`androidx.credentials:credentials:1.2.0`). Lowering Lifecycle to 2.2.0 moved
the failure to Credentials. Those are dependency/API constraints, not just a
stale minSdk declaration.

The current release's BeaconDB endpoint and network-location behavior are
adapted in `KousakaNetworkLocation`, a small API-14 provider service. Keeping
GmsCore 0.2.27 preserves its working ICS-era authentication, device
registration, and MCS/GCM code. This avoids downgrading the current source's
many unrelated AndroidX/UI dependencies or shipping a newer provider interface
that CM9 cannot bind.

GmsCore 0.2.27 declares minSdk 14 / targetSdk 29 and compiles against SDK 31.
Its release build completed with AGP 7.2.1, Gradle 7.3.3, Kotlin 1.7.10,
AndroidX AppCompat 1.4.2, Core 1.8.0, and Lifecycle 2.5.1. The selected
VTM/no-Nearby variant is filtered to the d2vzw's `armeabi-v7a` ABI, and passed
D8, `lintVital`, and full Android Lint. Full Lint reports 0 errors (365 upstream
warnings). Its only API-age warning is the `READ_EXTERNAL_STORAGE` string
constant (API 16), used only by runtime-permission checks gated to API 23+; it
is not invoked on ICS. Manifest attributes introduced after API 14 are ignored
by the ICS package parser and are not relied on by the API-14 code paths. Its
Maven dependencies resolve
from Maven Central and Google's Maven repository. The optional Mapbox flavor
does not currently build with this toolchain: its SLF4J 2.1.0-alpha1 runtime
artifact causes D8 to throw a NullPointerException. We use the upstream VTM
maps flavor, which avoids that unrelated flavor-specific failure.

The included source snapshot has two Kousaka adjustments:

* Remove the obsolete JCenter mirror so the Cronet native AAR resolves from
  Maven Central with the correct packaging.
* Use `Build.CPU_ABI` when the Conscrypt fallback loads on API 14; the
  `ApplicationInfo.primaryCpuAbi` field is only available from API 21. The
  network provider APK carries the matching Conscrypt JNI library for that
  fallback path.
* Declare `android.permission.STATUS_BAR` and report internet condition 100
  after successful MCS/GCM login, then 0 when MCS tears down. CM9's ICS
  `ConnectivityService` turns that hint into `EXTRA_INET_CONDITION`, and
  SystemUI selects the existing orange `*_fully` network assets when the
  condition is above 50. Reflection keeps this optional behavior from
  introducing a compile-time dependency on the hidden method.

Upstream 0.2.27 still contains check-in/device registration, Google account
authentication, MCS/GCM, and the UnifiedNlp provider and backend interfaces.
The release note cautions that device registration is disabled by default in
some upgrade paths; its setting must be enabled during setup if the user wants
Google device registration. UnifiedNlp provides the API and backend loader;
the CM9 framework also requires an API-14 `ILocationProvider` service for
network location. `KousakaNetworkLocation` supplies that service and uses
BeaconDB over the network. See `networklocation/README.md` for the source
analysis, protocol/TLS compatibility details, and certificate pin.

## Fallback

The upstream **0.2.15.204713** implementation remains available at
`fallback-0.2.15/source`, and its custom API-14 VTM/no-Nearby APK is preserved
as `prebuilt/GmsCore-0.2.15.204713-unsigned.apk`. It includes the same
signature-spoof metadata and Kousaka MCS network-condition hook. To use it,
replace `prebuilt/GmsCore.apk` with that fallback APK before building the ROM.
The upstream signed 0.2.15 APK is also retained at the device tree's
`prebuilt/GmsCore-0.2.15.204713.apk` for reference.

## Building GmsCore

Install Android SDK platform 31 and build-tools 33.0.0, and use JDK 11. Then:

```sh
ANDROID_SDK_ROOT=/path/to/android-sdk \
JAVA_HOME=/path/to/jdk-11 \
  ./scripts/build-microg-gmscore.sh 0.2.27
```

Use `0.2.15` instead to rebuild the fallback source. The script builds only the
VTM/no-Nearby release variant and places its unsigned APK at
`prebuilt/GmsCore.apk`. The Android ROM build signs it with the platform key
through `device/samsung/d2vzw/Android.mk`. The first run initializes local Git
metadata from the checked-in source snapshot because upstream Gradle derives
version metadata from Git tags.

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
