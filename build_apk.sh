#!/usr/bin/env bash
set -euo pipefail

PROJECT="/home/antigravity/ALBAZ_PRO"
SRC_DIR="$PROJECT/app/src/main"
BUILD="$PROJECT/build"
SDK="/opt/android-sdk"
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"

rm -rf "$BUILD"
mkdir -p "$BUILD/gen" "$BUILD/obj" "$BUILD/dex" "$BUILD/res_compiled"

echo "1) Compiling resources with aapt2..."
"$BT/aapt2" compile --dir "$SRC_DIR/res" -o "$BUILD/res_compiled.zip"

echo "2) Linking APK skeleton & generating R.java..."
"$BT/aapt2" link \
  -I "$PLATFORM" \
  --manifest "$SRC_DIR/AndroidManifest.xml" \
  --java "$BUILD/gen" \
  -o "$BUILD/unsigned_base.apk" \
  --auto-add-overlay \
  "$BUILD/res_compiled.zip"

echo "3) Compiling Java sources (target Java 11 bytecode for d8)..."
find "$SRC_DIR/java" "$BUILD/gen" -name "*.java" > "$BUILD/sources.txt"
javac -encoding UTF-8 -source 11 -target 11 \
  -cp "$PLATFORM" \
  -d "$BUILD/obj" \
  @"$BUILD/sources.txt"

echo "4) Converting bytecode to classes.dex with d8..."
find "$BUILD/obj" -name "*.class" > "$BUILD/classes.txt"
"$BT/d8" --lib "$PLATFORM" --min-api 26 --output "$BUILD/dex" $(cat "$BUILD/classes.txt")

echo "5) Packaging classes.dex into APK..."
cp "$BUILD/unsigned_base.apk" "$BUILD/unsigned_full.apk"
(cd "$BUILD/dex" && zip -q -j "$BUILD/unsigned_full.apk" classes.dex)

echo "6) Aligning APK with zipalign..."
"$BT/zipalign" -f -p 4 "$BUILD/unsigned_full.apk" "$BUILD/aligned.apk"

echo "7) Creating signing keystore (if needed) & signing APK (v1+v2+v3)..."
KEYSTORE="$PROJECT/albaz_pro_release.jks"
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass albazpro2026 \
    -keypass albazpro2026 \
    -alias albazpro \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=ALBAZ PRO, OU=Widgets, O=ALBAZ, L=Tripoli, C=LY" >/dev/null 2>&1
fi

OUT_APK="/home/antigravity/ALBAZ_PRO.apk"
"$BT/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:albazpro2026 \
  --key-pass pass:albazpro2026 \
  --ks-key-alias albazpro \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out "$OUT_APK" \
  "$BUILD/aligned.apk"

echo "8) Verifying APK signature & badging..."
"$BT/apksigner" verify --verbose "$OUT_APK"
"$BT/aapt2" dump badging "$OUT_APK" | head -n 25
ls -lh "$OUT_APK"
echo "BUILD SUCCESS: $OUT_APK"
