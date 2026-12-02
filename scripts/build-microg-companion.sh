#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPANION_DIR="$ROOT_DIR/microg/companion"
UPSTREAM_COMMIT="133090a90ca4db236d292890f0506ceddf9f2fd3"
SDK_DIR="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"

if [[ -z "$SDK_DIR" || ! -d "$SDK_DIR/platforms/android-30" || \
      ! -d "$SDK_DIR/build-tools/30.0.3" ]]; then
  echo 'Set ANDROID_SDK_ROOT to an SDK with platform 30 and build-tools 30.0.3.' >&2
  exit 1
fi
if [[ -z "${JAVA_HOME:-}" || ! -x "$JAVA_HOME/bin/java" ]]; then
  echo 'Set JAVA_HOME to a JDK 17 installation.' >&2
  exit 1
fi

BUILD_ROOT="$(mktemp -d "${TMPDIR:-/tmp}/kousaka-companion.XXXXXX")"
if [[ "${COMPANION_KEEP_BUILD:-0}" == 1 ]]; then
  trap 'echo "Preserved Companion build directory: $BUILD_ROOT"' EXIT
else
  trap 'rm -rf "$BUILD_ROOT"' EXIT
fi

git clone "$COMPANION_DIR/fakestore-v0.2.1.bundle" "$BUILD_ROOT/source"
git -C "$BUILD_ROOT/source" checkout --detach "$UPSTREAM_COMMIT"
printf 'sdk.dir=%s\n' "$SDK_DIR" > "$BUILD_ROOT/source/local.properties"
export PATH="$JAVA_HOME/bin:$PATH"
cd "$BUILD_ROOT/source"
./gradlew :fake-store:assembleRelease --no-daemon --console=plain

APK="$BUILD_ROOT/source/fake-store/build/outputs/apk/release/fake-store-release-unsigned.apk"
test -s "$APK"
install -m 0644 "$APK" "$COMPANION_DIR/prebuilt/Companion.apk"
sha256sum "$COMPANION_DIR/prebuilt/Companion.apk"
echo 'Companion.apk is ready; the Android build signs it with the ROM platform key.'
