# microG Companion for Ice Cream Sandwich

The device builds the system app Companion.apk from the unsigned prebuilt in
this directory. The prebuilt comes from the vending-app module in Kousaka's
GmsCore fork, based on upstream v0.3.18.252432. It uses the package name
com.android.vending. The ROM build signs it with the device platform key.

To regenerate the prebuilt from a synced Android source tree, use JDK 17,
Android SDK platform 35 and Build Tools 35.0.0 on the host:

    JAVA_HOME=/path/to/jdk-17 ANDROID_HOME=/path/to/android-sdk \
      device/samsung/d2vzw/scripts/build-microg-companion.sh

The script reads external/GmsCore at its checked-out revision. Override
GMSCORE_SOURCE_DIR to use another checkout. The module uses Lifecycle 2.6.2.
ICS changes cover the remote device profile, device capability collection,
cursor cleanup, install-time permissions and licensing notifications.

On an ARM API 14 emulator with Kousaka GmsCore installed, a client bound to
licensing, billing and install referrer and received the organic referrer.
The upstream Compose checkout uses ViewGroup.isAttachedToWindow() on a
platform that lacks it. On pre-21 systems the service returns
BILLING_UNAVAILABLE for checkout and the purchase activity is disabled.
Google-account license validation and purchases require separate live testing.

The previous FakeStore v0.2.1 is retained in fakestore-v0.2.1.bundle at
133090a90ca4db236d292890f0506ceddf9f2fd3. To rebuild it, use
scripts/build-legacy-fakestore.sh with SDK 30 and Build Tools 30.0.3.
Its output is prebuilt/FakeStore.apk. The ROM includes Companion.apk.
