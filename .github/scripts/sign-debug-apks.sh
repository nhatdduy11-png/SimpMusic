#!/usr/bin/env bash
set -euo pipefail

release_dir=${1:?Pass the release APK directory}
tools=$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)
tmp=$(mktemp -d "$RUNNER_TEMP/apk-signing.XXXXXXXX")
trap 'rm -rf -- "$tmp"' EXIT

# Use one ephemeral Android debug key for every ABI in this job.
keytool -genkeypair -keystore "$tmp/debug.keystore" -alias androiddebugkey \
  -storepass android -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"

shopt -s failglob
for apk in "$release_dir"/*-unsigned.apk; do
  signed="${apk%-unsigned.apk}-debug-signed.apk"
  "$tools/zipalign" -P 16 -f 4 "$apk" "$tmp/aligned.apk"
  "$tools/apksigner" sign --ks "$tmp/debug.keystore" --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android --out "$signed" "$tmp/aligned.apk"
  "$tools/apksigner" verify --verbose --print-certs "$signed"
  "$tools/zipalign" -c -P 16 4 "$signed"
done
