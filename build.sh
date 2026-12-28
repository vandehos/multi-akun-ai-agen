#!/usr/bin/env bash
# Build manual tanpa Gradle: aapt2 -> javac -> d8 -> zipalign -> apksigner.
# Prasyarat: tools/jdk (Temurin 17) dan tools/android-sdk berisi
# platforms/android-34 + build-tools/34.0.0 (unduhan resmi adoptium/dl.google.com).
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="$PWD/tools/jdk"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="$PWD/tools/android-sdk"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
OUT="$PWD/build"
rm -rf "$OUT"; mkdir -p "$OUT/res" "$OUT/classes" "$OUT/dex"

# 1) Kompilasi + link resource, hasilkan APK dasar + R.java
"$BT/aapt2" compile --dir src/res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$ANDROID_JAR" \
  --manifest src/AndroidManifest.xml --java "$OUT" "$OUT/res.zip"

# 2) Kompilasi Java terhadap android.jar
find src/java "$OUT" -name '*.java' > "$OUT/sources.txt"
"$JAVA_HOME/bin/javac" -source 8 -target 8 -classpath "$ANDROID_JAR" \
  -d "$OUT/classes" @"$OUT/sources.txt"

# 3) Dex
"$BT/d8" --lib "$ANDROID_JAR" --min-api 28 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')

# 4) Masukkan classes.dex ke APK, sejajarkan, tanda tangani (debug key lokal)
cd "$OUT/dex" && zip -q "$OUT/base.apk" classes.dex && cd "$OLDPWD"
"$BT/zipalign" -f 4 "$OUT/base.apk" "$OUT/aligned.apk"
if [ ! -f tools/debug.keystore ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore tools/debug.keystore \
    -storepass android -keypass android -alias muse4akun \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Muse 4 Akun Prototipe, O=vandehos, C=ID" >/dev/null 2>&1
fi
if [ "${SIGN_RELEASE:-0}" = "1" ]; then
  # Kunci rilis khusus (audit sibro/ether): kata sandi di berkas mode 600,
  # tidak pernah dicetak. Sidik jari sertifikat dipublikasikan di README.
  RPW="$(cat tools/release-keystore.pass)"
  "$BT/apksigner" sign --ks tools/release.keystore --ks-pass "pass:$RPW" \
    --key-pass "pass:$RPW" --out muse-4akun.apk "$OUT/aligned.apk"
else
  "$BT/apksigner" sign --ks tools/debug.keystore --ks-pass pass:android \
    --key-pass pass:android --out muse-4akun.apk "$OUT/aligned.apk"
fi
"$BT/apksigner" verify --verbose muse-4akun.apk
echo "OK: muse-4akun.apk"
