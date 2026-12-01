# Kousaka network location provider

CM9's shared d2-common overlay configures the framework to bind the action
`com.google.android.location.NetworkLocationProvider`. Its `ILocationProvider`
interface predates the service interface used by current Android releases.
Current GmsCore (upstream v0.3.18.252432, commit
`f686900c68aa84d1605b52304f6615f3593c6f50`) builds with API 35, but declares
minSdk 19 and exposes only the newer location-provider service actions. Lowering
its minSdk to 14 fails manifest merging because `androidx.webkit:webkit:1.10.0`
requires API 19. The current source therefore cannot simply replace the existing
ICS-compatible GmsCore APK.

This companion system app implements the CM9 provider interface using the
framework's `com.android.location.provider` library. It scans nearby Wi-Fi
access points and queries the current BeaconDB Ichnaea endpoint at
`https://api.beacondb.net/v1/geolocate`. The radio identifiers and signal
strengths from those scan results are sent to BeaconDB to obtain a coarse
location. On d2vzw it also submits the legacy CDMA system/network/base-station
identifiers when Android exposes them. GSM/LTE cell-info APIs were added after
ICS, so this provider does not attempt to use those newer interfaces.

Android 4.0.4 does not support TLS 1.2 in its platform TLS implementation, while
the BeaconDB endpoint requires TLS 1.2. The provider therefore asks the already
installed GmsCore to install its bundled Conscrypt provider, then uses the
bundled ISRG Root X1 certificate as the sole trust anchor for this HTTPS
connection. Normal HTTPS hostname verification remains enabled. The certificate
is at `res/raw/isrg_root_x1.pem`; its SHA-256 fingerprint is
`96:BC:EC:06:26:49:76:F3:74:60:77:9A:CF:28:C5:A7:CF:E8:A3:C0:AA:E1:1A:8F:FC:EE:05:C0:BD:DF:08:C6`.
This is scoped to the network
provider and does not modify Android's system-wide CA store.

The GmsCore Conscrypt JNI library is also included in the provider APK so its
API-14 fallback loader can extract it if GmsCore's class loader cannot resolve
the native library directly. Its SHA-256 is
`bb376de7f607581871ebc63f38ca7e7892e6353f44136817da44a37dde2c012b`. The
GmsCore loader uses `Build.CPU_ABI` on ICS; `ApplicationInfo.primaryCpuAbi` is
only queried on Android 5.0 and later.

The service is included by `device.mk`, signed with the platform key, and
registered under the action already selected by the CM9 d2-common overlay. It
does not modify the boot image, modem, bootloader, PIT, or NV provisioning.
