#!/bin/bash
# Build APK Mora Digcam Nayla tanpa Gradle: aapt2 + javac + d8 + zipalign + apksigner.
# Keystore TIDAK disimpan di repo. CI membaca keystore yang sama dengan
# build lokal tes33 dari GitHub Secrets; tanpa secret jatuh ke debug sementara.
set -euo pipefail
cd "$(dirname "$0")/.."

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
BT="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-35/android.jar"
OUT=out
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/compiled.zip"
"$BT/aapt2" link -o "$OUT/unsigned.apk" -I "$JAR" \
  --manifest app/src/main/AndroidManifest.xml \
  --java "$OUT/gen" --min-sdk-version 29 --target-sdk-version 33 \
  "$OUT/compiled.zip"

find app/src/main/java "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 11 -target 11 -cp "$JAR" -d "$OUT/classes" @"$OUT/sources.txt"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --lib "$JAR" --min-api 29 --output "$OUT/dex" @"$OUT/classes.txt"

cp "$OUT/unsigned.apk" "$OUT/with-dex.apk"
zip -j -q "$OUT/with-dex.apk" "$OUT/dex/classes.dex"
# Inti Rust bila sudah dibangun CI; tanpa .so aplikasi memakai fallback Java.
if [ -d app/src/main/jniLibs ]; then
  (cd app/src/main && zip -r -q "../../../$OUT/with-dex.apk" jniLibs)
fi
"$BT/zipalign" -f 4 "$OUT/with-dex.apk" "$OUT/aligned.apk"

# Signing: utamakan keystore yang sama dengan build lokal tes33 lewat
# GitHub Secrets (MORA_KEYSTORE_BASE64, MORA_KEYSTORE_PASSWORD,
# MORA_KEY_ALIAS, MORA_KEY_PASSWORD) supaya APK CI bisa menimpa install lama.
# Nilai secret tidak pernah dicetak; file keystore sementara dihapus sesudah sign.
EXPECTED_SHA256="225fe7d9645f5f3831494b2c4168721aa9588f355a485d16cdb764f3696e9ce7"
TMP_KS=""
cleanup_ks() { [ -n "$TMP_KS" ] && rm -f "$TMP_KS"; }
trap cleanup_ks EXIT

if [ -n "${MORA_KEYSTORE_BASE64:-}" ]; then
  : "${MORA_KEYSTORE_PASSWORD:?Secret MORA_KEYSTORE_PASSWORD kosong}"
  : "${MORA_KEY_ALIAS:?Secret MORA_KEY_ALIAS kosong}"
  : "${MORA_KEY_PASSWORD:?Secret MORA_KEY_PASSWORD kosong}"
  TMP_KS="$(mktemp)"
  chmod 600 "$TMP_KS"
  printf '%s' "$MORA_KEYSTORE_BASE64" | base64 -d > "$TMP_KS"
  "$BT/apksigner" sign --ks "$TMP_KS" \
    --ks-pass env:MORA_KEYSTORE_PASSWORD \
    --key-pass env:MORA_KEY_PASSWORD \
    --ks-key-alias "$MORA_KEY_ALIAS" \
    --out "$OUT/MoraDigcam-Nayla.apk" "$OUT/aligned.apk"
  cleanup_ks; TMP_KS=""
  CERT="$("$BT/apksigner" verify --print-certs "$OUT/MoraDigcam-Nayla.apk" \
    | grep -i 'SHA-256 digest' | head -1 | grep -oiE '[0-9a-f]{64}' | tr 'A-F' 'a-f')"
  if [ "$CERT" != "$EXPECTED_SHA256" ]; then
    echo "FAIL: fingerprint sertifikat APK CI tidak sama dengan tes33 lokal." >&2
    echo "Periksa secret MORA_KEYSTORE_BASE64/MORA_KEY_ALIAS, jangan install APK ini menimpa." >&2
    exit 1
  fi
  echo "OK: APK ditandatangani keystore yang sama dengan tes33, bisa menimpa install lama."
elif [ -n "${MORA_KEYSTORE:-}" ] && [ -f "${MORA_KEYSTORE:-}" ]; then
  "$BT/apksigner" sign --ks "$MORA_KEYSTORE" \
    --ks-pass env:MORA_KEYSTORE_PASSWORD \
    --key-pass env:MORA_KEY_PASSWORD \
    --ks-key-alias "${MORA_KEY_ALIAS:-androiddebugkey}" \
    --out "$OUT/MoraDigcam-Nayla.apk" "$OUT/aligned.apk"
else
  echo "::warning::Secret keystore kosong, memakai debug keystore sementara. APK ini TIDAK bisa menimpa install tes33 lokal, jangan uninstall demi memasangnya."
  KS="$OUT/debug.keystore"
  keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Mora Digcam Nayla,O=Mora,C=ID" >/dev/null 2>&1
  "$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
    --out "$OUT/MoraDigcam-Nayla.apk" "$OUT/aligned.apk"
  rm -f "$KS"
fi
"$BT/apksigner" verify "$OUT/MoraDigcam-Nayla.apk"
echo BUILD_OK "$OUT/MoraDigcam-Nayla.apk"
