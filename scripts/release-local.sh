#!/usr/bin/env bash
# Build a release APK signed with your own key, and optionally install it. It is the FOSS
# flavour: no Google Play Services, no Firebase or Crashlytics, no Cast.
#
#   scripts/release-local.sh             build and verify the signature
#   scripts/release-local.sh --install   also `adb install -r` it on the connected device
#
# The key is ~/.android/echo-release.keystore (alias "echo", outside the repo) and its
# password is the macOS Keychain item "echo-music-release-keystore". Override with
# ECHO_RELEASE_KEYSTORE / ECHO_RELEASE_KEY_ALIAS / ECHO_RELEASE_KEYCHAIN_ITEM.
# macOS only (it reads the Keychain). Back up the keystore: without it this install can
# never be updated in place.
set -euo pipefail
cd "$(dirname "$0")/.."

keystore="${ECHO_RELEASE_KEYSTORE:-$HOME/.android/echo-release.keystore}"
alias_name="${ECHO_RELEASE_KEY_ALIAS:-echo}"
keychain_item="${ECHO_RELEASE_KEYCHAIN_ITEM:-echo-music-release-keystore}"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
apk="app/build/outputs/apk/universalFoss/release/app-universal-foss-release.apk"

[ -f "$keystore" ] || { echo "release-local: no keystore at $keystore" >&2; exit 1; }
if [ -z "${JAVA_HOME:-}" ] && command -v brew >/dev/null; then
  JAVA_HOME="$(brew --prefix openjdk@21)/libexec/openjdk.jdk/Contents/Home"
fi
export JAVA_HOME ANDROID_HOME="$sdk" ANDROID_SDK_ROOT="$sdk"

# app/build.gradle.kts signs "release" with app/keystore/release.keystore when it exists,
# reading the passwords from these variables. The link is git-ignored.
STORE_PASSWORD="$(security find-generic-password -s "$keychain_item" -w)" \
  || { echo "release-local: password not found in the Keychain item '$keychain_item'" >&2; exit 1; }
export STORE_PASSWORD KEY_PASSWORD="$STORE_PASSWORD" KEY_ALIAS="$alias_name"
mkdir -p app/keystore
ln -sf "$keystore" app/keystore/release.keystore

./gradlew --console=plain :app:assembleUniversalFossRelease

apksigner="$(ls "$sdk"/build-tools/*/apksigner | tail -1)"
echo
"$apksigner" verify --print-certs "$apk" | grep -E "Signer #1 certificate (DN|SHA-256)"
if "$apksigner" verify --print-certs "$apk" | grep -q "CN=Android Debug"; then
  echo "release-local: the APK is signed with the DEBUG key, not yours" >&2; exit 1
fi
echo "Built $apk ($(du -h "$apk" | cut -f1))"

if [ "${1:-}" = "--install" ]; then
  "$sdk/platform-tools/adb" install -r "$apk" || {
    echo "release-local: if this says INSTALL_FAILED_UPDATE_INCOMPATIBLE, an app with the same id" >&2
    echo "signed by another key is installed; Android will not replace it. Uninstalling it" >&2
    echo "deletes its data, so do that yourself if you want to." >&2
    exit 1
  }
fi
