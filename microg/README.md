# microG for d2vzw / Android 4.0.4

The ROM installs `GmsCore` and the legacy `GsfProxy` as system apps. The
signature-spoofing framework change lives in `frameworks/base`; no Google
bootloader, radio, or provisioning files are part of this integration.

## Selected GmsCore revision

The selected source is the Project Kousaka fork at
[`Project-Kousaka-CM/GmsCore`](https://github.com/Project-Kousaka-CM/GmsCore),
branch `kousaka-ics`, based on upstream **v0.3.18.252432** at commit
`f686900c68aa84d1605b52304f6615f3593c6f50`. The Android local manifest pins
the fork revision; `external/GmsCore/UPSTREAM_REVISION` records its upstream
base.
This revision was selected after building it with Android SDK platform 35,
build-tools 35.0.0, and JDK 17. The packaged APK declares minSdk 14 / targetSdk
29 and uses DEX 035. The source explicitly overrides dependency manifest floors
to permit installation on ICS, and includes compatibility changes for core
account, GServices, GCM, and location paths.

The first device run exposed an OkHttp 5.3.2 startup crash on API 15. Its
Android platform registry now falls back to OkHttp's common socket/TLS platform
below API 21. The adapter patch is pinned under
`external/GmsCore/compat/okhttp-android-ics/` and selected through the local Maven
repository in the GmsCore source tree. The ICS build omits the optional BLE
Exposure Notifications package and its settings action.

The native Holo Settings rebuild uses GmsCore source commit
`05469837891aca43f82e5e3118b89de04fbc0ee9`. Both GmsCore and Companion use
framework preferences with their existing keys. The ROM signs both prebuilts
with the device platform certificate.

Lowering minSdk does not make every feature in modern GmsCore functional on
Android 4.0.4. Full lint reports 21 API findings in newer optional Wallet,
Folsom secure-box/device-management, and semantic location-history code, plus
38 RTL layout findings. Those paths are unsupported on ICS and separate from
network geolocation. The ordinary Google account path uses a native
ICS-compatible account-resolution activity. APK assembly and release vital
lint pass. The API 15 OkHttp crash was reproduced from handset logs and the
compatibility rebuild includes its fallback. On-device verification confirmed
microG Settings opens, and after Android's master Location switch was enabled,
the CM9 network provider successfully reported a coarse BeaconDB/IP fallback
fix. The `/o/android/auth` browser sign-in completed 2FA, added the account to
Android's account list, and left microG account-management pages authenticated.
Those secondary account pages still have ICS WebView rendering and interaction
problems.

CM9's `LocationManagerService` binds the legacy
`com.google.android.location.NetworkLocationProvider` action and the ICS
`ILocationProvider` binder. GmsCore 0.3.18 exports only the later v2/v3 location
provider actions, so Kousaka retains its small `KousakaNetworkLocation` CM9
adapter for `LocationManager.NETWORK_PROVIDER`. GmsCore's integrated provider
engine is also pointed at BeaconDB for clients using microG's location APIs.
The current BeaconDB service accepts GSM/WCDMA/LTE/NR tower records but not
CDMA. The Kousaka and GmsCore providers therefore omit CDMA records to avoid
invalidating Wi-Fi requests; CDMA-only requests use the documented coarse IP
fallback. Accurate CDMA-only positioning needs a CDMA-capable database with
coverage for the handset's SID/NID/BID.

Kousaka GmsCore compatibility changes are kept as separate commits in the
fork's `kousaka-ics` branch. A device-tree summary is in `PATCHES.md`:

* Load Conscrypt and VTM Maps JNI with `Build.CPU_ABI` on API 14, using
  `ApplicationInfo.primaryCpuAbi` only on API 21 and later.
* Report MCS connectivity through ICS's hidden `reportInetCondition` method
  after GCM login and on teardown. Reflection keeps the code compilable against
  the public SDK; CM9 ConnectivityService translates the hint into the native
  orange network icons.
* Route GmsCore's integrated online location client to BeaconDB, and use its IP
  fallback for CDMA-only cell observations rather than sending an unsupported
  radio type.

The prior 0.3.0 snapshot is preserved in `fallback-0.3.0/source`; 0.2.29,
0.2.27 and 0.2.15 snapshots are also retained as fallbacks. The Kousaka legacy provider described in
`networklocation/README.md` remains the Android 4.0 system network provider.

## Building GmsCore

For the selected 0.3.18 source, sync `external/GmsCore` through the local
manifest, install Android SDK platform 35 and build-tools 35.0.0, and use JDK
17:

```sh
ANDROID_SDK_ROOT=/path/to/android-sdk \
JAVA_HOME=/path/to/jdk-17 \
  device/samsung/d2vzw/scripts/build-microg-gmscore.sh 0.3.18
```

The previous 0.3.3 source is preserved at `fallback-0.3.3`; 0.3.0 and 0.2.29
also use JDK 17 / SDK 33, while 0.2.27 and 0.2.15 use JDK 11 / SDK 31 and
build-tools 33.0.0. These older builds remain available by passing their version
to the script. It places the unsigned APK at `microg/prebuilt/GmsCore.apk`; the
Android ROM build signs it with the platform key through `device/samsung/d2vzw/Android.mk`.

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
