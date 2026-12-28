#!/usr/bin/env bash
# Build versi publik: donasi terkunci, lalu kembalikan source ke versi pemilik.
set -euo pipefail
cd "$(dirname "$0")"
CFG=src/java/com/vandehos/muse4akun/DonasiConfig.java
MAN=src/AndroidManifest.xml
cp "$CFG" /tmp/DonasiConfig.java.bak
cp "$MAN" /tmp/AndroidManifest.xml.bak
trap 'cp /tmp/DonasiConfig.java.bak "$CFG"; cp /tmp/AndroidManifest.xml.bak "$MAN"' EXIT
sed -i 's/PUBLIK = false/PUBLIK = true/' "$CFG"
sed -i 's/versionCode="[0-9]*"/versionCode="100"/; s/versionName="[^"]*"/versionName="1.0-beta-publik"/' "$MAN"
SIGN_RELEASE=1 ./build.sh
cp muse-4akun.apk multi-akun-ai-agen-publik.apk
echo "OK publik: multi-akun-ai-agen-publik.apk"
