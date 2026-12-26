#!/bin/bash
# Baut build/Zugfuehrer.apk. Aufruf: VERSION=1.2.3 ./build.sh
# Braucht JDK, zip und das Android-SDK (ANDROID_HOME) mit platforms;android-34 und build-tools;35.0.0.
# Signiert mit KEYSTORE_FILE und KEYSTORE_PASSWORD; ohne KEYSTORE_FILE entsteht ein Wegwerfschlüssel zum Testen.
set -euo pipefail
cd "$(dirname "$0")"

VERSION=${VERSION:-0.0.0}
[[ $VERSION =~ ^([0-9]+)\.([0-9]{1,3})\.([0-9]{1,3})$ ]] || { echo "Ungültige VERSION: $VERSION" >&2; exit 1; }
CODE=$((10#${BASH_REMATCH[1]} * 1000000 + 10#${BASH_REMATCH[2]} * 1000 + 10#${BASH_REMATCH[3]}))
JAR=$ANDROID_HOME/platforms/android-34/android.jar
TOOLS=$ANDROID_HOME/build-tools/35.0.0

rm -rf build
mkdir -p build/classes build/dex
"$TOOLS/aapt2" compile --dir res -o build/res.zip
"$TOOLS/aapt2" link --manifest AndroidManifest.xml -I "$JAR" -A assets \
  --version-code "$CODE" --version-name "$VERSION" -o build/app.apk build/res.zip
find src -name '*.java' -print0 | xargs -0 javac -nowarn -source 8 -target 8 -encoding UTF-8 -bootclasspath "$JAR" -d build/classes
find build/classes -name '*.class' -print0 | xargs -0 "$TOOLS/d8" --release --min-api 23 --lib "$JAR" --output build/dex
zip -qj build/app.apk build/dex/classes.dex
"$TOOLS/zipalign" -p 4 build/app.apk build/aligned.apk

if [ -z "${KEYSTORE_FILE:-}" ]; then
  echo "Kein KEYSTORE_FILE gesetzt: signiere mit einem Wegwerfschlüssel."
  KEYSTORE_FILE=build/test.keystore
  KEYSTORE_PASSWORD=wegwerf
  keytool -genkeypair -keystore "$KEYSTORE_FILE" -storepass "$KEYSTORE_PASSWORD" -alias test \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Zugfuehrer Test"
fi
export KEYSTORE_PASSWORD
"$TOOLS/apksigner" sign --ks "$KEYSTORE_FILE" --ks-pass env:KEYSTORE_PASSWORD --out build/Zugfuehrer.apk build/aligned.apk
"$TOOLS/apksigner" verify --print-certs build/Zugfuehrer.apk
