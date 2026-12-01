# microG for d2vzw / Android 4.0.4

The ROM installs `GmsCore` and the legacy `GsfProxy` as system apps. The
signature-spoofing framework change lives in `frameworks/base`; no Google
bootloader, radio, or provisioning files are part of this integration.

## Selected GmsCore revision

The selected source is upstream **v0.3.3.240913**, pinned to commit
`52a08bad9da51915c196a8d56a451dfc07824695` in `source/UPSTREAM_REVISION`.
This is the newest examined pre-Compose release that can be made API 14
compatible while retaining its authentication flows. Starting at v0.3.1,
upstream raises minSdk to 19 and uses AndroidX dependencies with the same floor;
v0.3.3 can use the v0.3.0 API-14-compatible AndroidX versions after source
compatibility fixes. v0.3.4 adds Compose authentication UI with an API 21
runtime floor, so it is not a suitable direct backport. GmsCore 0.3.3 builds
with JDK 17, Android SDK platform 34, and build-tools 34.0.0. Its APK declares
minSdk 14 / targetSdk 29 and contains DEX 035. The build and lint pass; runtime
behavior on the SCH-I535 still needs handset verification.

CM9's `LocationManagerService` binds the legacy
`com.google.android.location.NetworkLocationProvider` action and the ICS
`ILocationProvider` binder. GmsCore 0.3.3 exports only the later v2/v3 location
provider actions, so Kousaka retains its small `KousakaNetworkLocation` CM9
adapter for `LocationManager.NETWORK_PROVIDER`. GmsCore's integrated provider
engine is also pointed at BeaconDB for clients using microG's location APIs.
The current BeaconDB service accepts GSM/WCDMA/LTE/NR tower records but not
CDMA. The Kousaka and GmsCore providers therefore omit CDMA records to avoid
invalidating Wi-Fi requests; CDMA-only requests use the documented coarse IP
fallback. Accurate CDMA-only positioning needs a CDMA-capable database with
coverage for the handset's SID/NID/BID.

Kousaka compatibility changes are kept in separate commits and documented in
`PATCHES.md`:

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

For the selected 0.3.3 source, install Android SDK platform 34 and build-tools
34.0.0, and use JDK 17:

```sh
ANDROID_SDK_ROOT=/path/to/android-sdk \
JAVA_HOME=/path/to/jdk-17 \
  device/samsung/d2vzw/scripts/build-microg-gmscore.sh 0.3.3
```

The same script can build the preserved 0.3.0 and 0.2.29 sources with JDK 17 / SDK 33,
or the 0.2.27 and 0.2.15 fallbacks with JDK 11 / SDK 31 and build-tools
33.0.0. It places the unsigned APK at `microg/prebuilt/GmsCore.apk`; the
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
