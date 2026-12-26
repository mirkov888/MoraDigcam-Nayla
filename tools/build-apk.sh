#!/bin/bash
# Build APK Mora Digcam Nayla tanpa Gradle: aapt2 + javac + d8 + zipalign + apksigner.
# Keystore TIDAK disimpan di repo. CI membuat debug keystore sementara;
# APK CI sertifikatnya beda dari build lokal, tidak bisa menimpa install lama.
set -euo pipefail
cd "$(dirname "$0")/.."

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
BT="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-35/android.jar"
OUT=out
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

# PNG biner tidak ikut snapshot teks; generate dari script art bila belum ada.
if [ ! -f app/src/main/res/drawable-xxhdpi/cam_0.png ] || [ ! -f app/src/main/res/drawable-xxxhdpi/ic_bg.png ]; then
  # Runner Ubuntu memakai PEP 668 (externally-managed-environment):
  # pip sistem ditolak, jadi generate PNG lewat venv sementara.
  VENV="$OUT/art-venv"
  python3 -m venv "$VENV"
  "$VENV/bin/pip" install --quiet cairosvg pillow
  "$VENV/bin/python" art/cams.py
  "$VENV/bin/python" art/icons.py
fi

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

KS="${MORA_KEYSTORE:-$OUT/debug.keystore}"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Mora Digcam Nayla,O=Mora,C=ID"
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --out "$OUT/MoraDigcam-Nayla.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify "$OUT/MoraDigcam-Nayla.apk"
echo BUILD_OK "$OUT/MoraDigcam-Nayla.apk"
