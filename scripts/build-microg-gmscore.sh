#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GMSCORE_DIR="$ROOT_DIR/microg"
ANDROID_TOP="$(cd "$ROOT_DIR/../../.." && pwd)"
VERSION="${1:-0.3.18}"
case "$VERSION" in
  0.3.18)
    SOURCE_DIR="${GMSCORE_SOURCE_DIR:-$ANDROID_TOP/external/GmsCore}"
    TAG="v0.3.18.252432"
    JAVA_MAJOR=17
    SDK_PLATFORM=35
    BUILD_TOOLS=35.0.0
    BUILD_TASK=':play-services-core:assembleVtmDefaultRelease'
    LINT_TASK=':play-services-core:lintVtmDefaultRelease'
    APK_RELATIVE=''
    ;;
  0.3.3)
    SOURCE_DIR="$GMSCORE_DIR/fallback-0.3.3/source"
    TAG="v0.3.3.240913"
    JAVA_MAJOR=17
    SDK_PLATFORM=34
    BUILD_TOOLS=34.0.0
    BUILD_TASK=':play-services-core:assembleVtmDefaultRelease'
    LINT_TASK=':play-services-core:lintVtmDefaultRelease'
    APK_RELATIVE=''
    ;;
  0.3.0)
    SOURCE_DIR="$GMSCORE_DIR/fallback-0.3.0/source"
    TAG="v0.3.0.233515"
    JAVA_MAJOR=17
    SDK_PLATFORM=33
    BUILD_TOOLS=33.0.1
    BUILD_TASK=':play-services-core:assembleVtmDefaultRelease'
    LINT_TASK=':play-services-core:lintVtmDefaultRelease'
    APK_RELATIVE='play-services-core/build/outputs/apk/vtmDefault/release/com.google.android.gms-233515000.apk'
    ;;
  0.2.29)
    SOURCE_DIR="$GMSCORE_DIR/fallback-0.2.29/source"
    TAG="v0.2.29.233013"
    JAVA_MAJOR=17
    SDK_PLATFORM=33
    BUILD_TOOLS=33.0.1
    BUILD_TASK=':play-services-core:assembleVtmDefaultRelease'
    LINT_TASK=':play-services-core:lintVtmDefaultRelease'
    APK_RELATIVE='play-services-core/build/outputs/apk/vtmDefault/release/play-services-core-vtm-default-release-unsigned.apk'
    ;;
  0.2.27)
    SOURCE_DIR="$GMSCORE_DIR/fallback-0.2.27/source"
    TAG="v0.2.27.223616"
    JAVA_MAJOR=11
    SDK_PLATFORM=31
    BUILD_TOOLS=33.0.0
    BUILD_TASK=':play-services-core:assembleWithVtmWithoutNearbyRelease'
    LINT_TASK=':play-services-core:lintWithVtmWithoutNearbyRelease'
    APK_RELATIVE='play-services-core/build/outputs/apk/withVtmWithoutNearby/release/play-services-core-withVtm-withoutNearby-release-unsigned.apk'
    ;;
  0.2.15)
    SOURCE_DIR="$GMSCORE_DIR/fallback-0.2.15/source"
    TAG="v0.2.15.204713"
    JAVA_MAJOR=11
    SDK_PLATFORM=31
    BUILD_TOOLS=33.0.0
    BUILD_TASK=':play-services-core:assembleWithVtmWithoutNearbyRelease'
    LINT_TASK=':play-services-core:lintWithVtmWithoutNearbyRelease'
    APK_RELATIVE='play-services-core/build/outputs/apk/withVtmWithoutNearby/release/play-services-core-withVtm-withoutNearby-release-unsigned.apk'
    ;;
  *)
    echo 'Choose GmsCore 0.3.18, 0.3.3, 0.3.0, 0.2.29, 0.2.27, or 0.2.15.' >&2
    exit 2
    ;;
esac
SDK_DIR="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"

if [[ -z "$SDK_DIR" || ! -d "$SDK_DIR" ]]; then
  echo 'Set ANDROID_SDK_ROOT to an Android SDK installation.' >&2
  exit 1
fi
if [[ ! -f "$SOURCE_DIR/settings.gradle" ]]; then
  echo "Missing GmsCore source tree at $SOURCE_DIR." >&2
  exit 1
fi
if [[ "$VERSION" == 0.3.18 && ! -f "$SOURCE_DIR/UPSTREAM_REVISION" ]]; then
  echo "Missing pinned GmsCore fork source at $SOURCE_DIR. Sync external/GmsCore or set GMSCORE_SOURCE_DIR." >&2
  exit 1
fi
if [[ ! -d "$SDK_DIR/platforms/android-$SDK_PLATFORM" || ! -d "$SDK_DIR/build-tools/$BUILD_TOOLS" ]]; then
  echo "GmsCore $VERSION requires SDK platform $SDK_PLATFORM and build-tools $BUILD_TOOLS under $SDK_DIR." >&2
  exit 1
fi
if [[ -z "${JAVA_HOME:-}" || ! -x "$JAVA_HOME/bin/java" ]]; then
  echo "Set JAVA_HOME to a JDK $JAVA_MAJOR installation for GmsCore $VERSION." >&2
  exit 1
fi

BUILD_ROOT="$(mktemp -d "${TMPDIR:-/tmp}/kousaka-gmscore.XXXXXX")"
if [[ "${GMSCORE_KEEP_BUILD:-0}" == 1 ]]; then
  trap 'echo "Preserved GmsCore build directory: $BUILD_ROOT"' EXIT
else
  trap 'rm -rf "$BUILD_ROOT"' EXIT
fi
BUILD_SOURCE_DIR="$BUILD_ROOT/source"
mkdir -p "$BUILD_SOURCE_DIR"
cp -a "$SOURCE_DIR/." "$BUILD_SOURCE_DIR/"
git -C "$BUILD_SOURCE_DIR" init -q
git -C "$BUILD_SOURCE_DIR" config user.name 'Kousaka Reproducible Build'
git -C "$BUILD_SOURCE_DIR" config user.email 'build@project-kousaka.invalid'
git -C "$BUILD_SOURCE_DIR" add -A
git -C "$BUILD_SOURCE_DIR" commit -q -m "Snapshot microG GmsCore $VERSION with Kousaka ICS compatibility changes"
git -C "$BUILD_SOURCE_DIR" tag "$TAG"

printf 'sdk.dir=%s\n' "$SDK_DIR" > "$BUILD_SOURCE_DIR/local.properties"
export PATH="$JAVA_HOME/bin:$PATH"

cd "$BUILD_SOURCE_DIR"
./gradlew "$BUILD_TASK" --no-daemon --console=plain
if [[ "${GMSCORE_FULL_LINT:-0}" == 1 ]]; then
  ./gradlew "$LINT_TASK" --no-daemon --console=plain
fi

if [[ -n "$APK_RELATIVE" ]]; then
  APK="$BUILD_SOURCE_DIR/$APK_RELATIVE"
else
  APK="$(find "$BUILD_SOURCE_DIR/play-services-core/build/outputs/apk/vtmDefault/release" -maxdepth 1 -type f -name 'com.google.android.gms-*.apk' -print -quit)"
fi
test -s "$APK"
install -m 0644 "$APK" "$GMSCORE_DIR/prebuilt/GmsCore.apk"
sha256sum "$GMSCORE_DIR/prebuilt/GmsCore.apk"
echo 'GmsCore.apk is ready; the Android build signs it with the ROM platform key.'
