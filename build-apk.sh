#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_DIR="$ROOT_DIR/app/src/main"
BUILD_DIR="$ROOT_DIR/build"
SDK_DIR="${ANDROID_HOME:-/opt/android-sdk}"
BUILD_TOOLS="$SDK_DIR/build-tools/35.0.0"
ANDROID_JAR="$SDK_DIR/platforms/android-35/android.jar"
KEYSTORE="$ROOT_DIR/.signing/jarvis-launcher.keystore"
OUT_APK="$BUILD_DIR/JarvisOS-Launcher-v2.0.apk"

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/res_compiled" "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex" "$ROOT_DIR/.signing"

echo "[1/6] Ensuring persistent signing keystore..."
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -noprompt \
    -keystore "$KEYSTORE" \
    -storepass android -alias jarvisos -keypass android \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=JarvisOS,O=StarkHUD,C=IN"
fi

echo "[2/6] Compiling Android resources (aapt2)..."
"$BUILD_TOOLS/aapt2" compile --dir "$APP_DIR/res" -o "$BUILD_DIR/res_compiled/resources.zip"

echo "[3/6] Linking resources & generating R.java..."
"$BUILD_TOOLS/aapt2" link \
  -o "$BUILD_DIR/unaligned.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP_DIR/AndroidManifest.xml" \
  --java "$BUILD_DIR/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 35 \
  --version-code 2 \
  --version-name "2.0.0" \
  --auto-add-overlay \
  "$BUILD_DIR/res_compiled/resources.zip"

echo "[4/6] Compiling Java sources (javac)..."
mapfile -t JAVA_FILES < <(find "$APP_DIR/java" "$BUILD_DIR/gen" -name "*.java" | sort)
javac -encoding UTF-8 --release 11 \
  -cp "$ANDROID_JAR" \
  -d "$BUILD_DIR/classes" \
  "${JAVA_FILES[@]}"

echo "[5/6] Dexing bytecode (d8)..."
mapfile -t CLASS_FILES < <(find "$BUILD_DIR/classes" -name "*.class" | sort)
"$BUILD_TOOLS/d8" \
  --release \
  --min-api 26 \
  --lib "$ANDROID_JAR" \
  --output "$BUILD_DIR/dex" \
  "${CLASS_FILES[@]}"

echo "[6/6] Packaging, aligning, signing & verifying APK..."
cp "$BUILD_DIR/unaligned.apk" "$BUILD_DIR/unsigned.apk"
(cd "$BUILD_DIR/dex" && zip -q "$BUILD_DIR/unsigned.apk" classes*.dex)
"$BUILD_TOOLS/zipalign" -f -p 4 "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/aligned.apk"
"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:android \
  --ks-key-alias jarvisos \
  --key-pass pass:android \
  --out "$OUT_APK" \
  "$BUILD_DIR/aligned.apk"

"$BUILD_TOOLS/apksigner" verify --print-certs "$OUT_APK"
"$BUILD_TOOLS/aapt2" dump badging "$OUT_APK" | sed -n '1,15p'
ls -lh "$OUT_APK"
echo "SUCCESS: $OUT_APK"
