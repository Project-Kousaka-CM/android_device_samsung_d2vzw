#!/usr/bin/env bash
set -euo pipefail
device_dir="$(cd "$(dirname "$0")/.." && pwd)"
source_dir="${GMSCORE_SOURCE_DIR:-$device_dir/../../../external/GmsCore}"
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
: "${JAVA_HOME:?Set JAVA_HOME to JDK 17}"
test -d "$sdk/platforms/android-35" && test -d "$sdk/build-tools/35.0.0" || {
  echo 'Companion requires Android SDK platform 35 and build-tools 35.0.0.' >&2
  exit 1
}
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
revision="$(git -C "$source_dir" rev-parse HEAD)"
git clone --quiet --shared --no-checkout "$source_dir" "$work/source"
cd "$work/source"
git checkout --quiet --detach "$revision"
# repo sync --no-tags omits the upstream tag used by Gradle for versioning.
tag=v0.3.18.252432
base=f686900c68aa84d1605b52304f6615f3593c6f50
git merge-base --is-ancestor "$base" HEAD
if ! git rev-parse --verify --quiet "refs/tags/$tag" >/dev/null; then
  git tag "$tag" "$base"
fi
export ANDROID_HOME="$sdk" PATH="$JAVA_HOME/bin:$PATH"
./gradlew :vending-app:assembleDefaultRelease --max-workers="${BUILD_JOBS:-4}" --console=plain
apk=(vending-app/build/outputs/apk/default/release/com.android.vending-*.apk)
test "${#apk[@]}" -eq 1
install -m 0644 "${apk[0]}" "$device_dir/microg/companion/prebuilt/Companion.apk"
sha256sum "$device_dir/microg/companion/prebuilt/Companion.apk"
