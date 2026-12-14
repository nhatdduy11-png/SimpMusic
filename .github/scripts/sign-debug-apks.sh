#!/usr/bin/env bash
set -euo pipefail

release_dir=${1:?Pass the release APK directory}
tools=$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)
tmp=$(mktemp -d "$RUNNER_TEMP/apk-signing.XXXXXXXX")
trap 'rm -rf -- "$tmp"' EXIT

# This fallback is for preview APKs. Release APKs use the repository's signing secrets.
# Actions restores the preview key so consecutive builds on the same ref can update in place.
keystore="${DINO_PREVIEW_KEYSTORE:-$tmp/debug.keystore}"
if [[ ! -f "$keystore" ]]; then
  mkdir -p -- "$(dirname "$keystore")"
  keytool -genkeypair -keystore "$keystore" -alias androiddebugkey \
    -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Dino Music Preview,O=Android,C=US"
fi

shopt -s failglob
for apk in "$release_dir"/*-unsigned.apk; do
  signed="${apk%-unsigned.apk}-debug-signed.apk"
  "$tools/zipalign" -P 16 -f 4 "$apk" "$tmp/aligned.apk"
  "$tools/apksigner" sign --ks "$keystore" --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android --out "$signed" "$tmp/aligned.apk"
  "$tools/apksigner" verify --verbose --print-certs "$signed"
  "$tools/zipalign" -c -P 16 4 "$signed"
done
