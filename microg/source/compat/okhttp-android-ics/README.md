# OkHttp 5 Android API 14 compatibility patch

The GmsCore 0.3.18 dependency graph resolves `com.squareup.okhttp3:okhttp`
to 5.3.2 because Wire 6.4.6 requests that version. Its Android platform
registry throws during `androidx.startup` initialization on API levels below
21, before GmsCore can open its main screen.

This AAR is built from upstream `com.squareup.okhttp3:okhttp-android:5.3.2`
(SHA-256 `f1a78812ebeef4d45eee0dbeb4f27347210f564d2b8ee411f012ce8573b0a658`)
with only `PlatformRegistry` replaced by the adjacent Java source. On API 14–20
it selects OkHttp's common `Platform`, which uses the platform socket and TLS
APIs without ALPN. API 21 and later retain upstream Android 5/10 selection.
The rest of the OkHttp 5.3.2 classes and AndroidX startup manifest remain
unchanged. GmsCore's own APIs and Wire remain at their current versions.

The compatibility AAR SHA-256 is
`74020c73745a1b475e1611d87c9ab1d61a8991dec4feb22dbe6c2f9fdab6e429`.
The project build substitutes it only for `okhttp-android`; OkHttp's common
5.3.2 implementation remains the resolved dependency.

This patch restores process startup on ICS. Network operations that need TLS
1.2 still require the installed Conscrypt provider; the Kousaka network
location service installs that provider before its BeaconDB request.
