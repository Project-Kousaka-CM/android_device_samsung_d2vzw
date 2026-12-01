# Kousaka network location provider

CM9's shared d2-common overlay configures the framework to bind the action
`com.google.android.location.NetworkLocationProvider` and expects Android 4.0's
`ILocationProvider` binder interface. GmsCore v0.2.28 and v0.2.29 still declare
minSdk 14, but their system-provider service exports only the Android v2/v3
provider actions; it cannot be bound directly by CM9. Starting at v0.3.2,
GmsCore declares minSdk 19, and current revisions also require newer AndroidX
APIs. The ROM therefore uses GmsCore v0.2.29 for its API-14-compatible Google
services implementation and this companion as the actual ICS system network
provider.

GmsCore's 0.2.29 bundled online service still uses Mozilla's retired Ichnaea
endpoint. This provider instead calls BeaconDB's compatible API at
`https://api.beacondb.net/v1/geolocate`.

This companion system app implements the CM9 provider interface using the
framework's `com.android.location.provider` library. It scans nearby Wi-Fi
access points and queries BeaconDB at `https://api.beacondb.net/v1/geolocate`.
Visible, globally administered access point identifiers and signal strengths
are sent to BeaconDB to obtain a coarse location. Hidden networks and SSIDs
ending in `_nomap` are filtered out. The current BeaconDB geolocate implementation
accepts GSM, WCDMA, LTE, and NR cell records, but not CDMA. Sending the d2vzw's
CDMA SID/NID/base-station tuple would make BeaconDB reject the whole request,
including valid Wi-Fi observations, so this provider omits CDMA tower data.
When the scan has fewer than two usable access points, the request leaves
BeaconDB's documented IP fallback enabled; that estimate is coarse and may
reflect the network egress location rather than the handset's precise
position. No Android APIs newer than ICS are used.

When Wi-Fi is disabled or a scan cannot be started, the provider can still
make a rate-limited request with BeaconDB's IP fallback enabled. It does not
depend on a Wi-Fi scan broadcast to trigger a request. Precise CDMA-only
location requires a backend that accepts CDMA identifiers; BeaconDB's current
geolocate API does not.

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
