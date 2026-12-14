#!/usr/bin/env bash
# Android shell only: never builds, exports or modifies the TanStack web app.
set -euo pipefail
: "${ANDROID_HOME:?Set ANDROID_HOME to an Android SDK containing platform 35 and build-tools 35.0.0}"
: "${JAVA_HOME:?Set JAVA_HOME to a JDK (17 or later)}"
ROOT="$(cd "$(dirname "$0")" && pwd)"
OUT="${1:-/tmp/vuka-apk}"
mkdir -p "$OUT/classes" "$OUT/dex"
OUT="$(cd "$OUT" && pwd)"
TOOLS="$ANDROID_HOME/build-tools/35.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
export PATH="$JAVA_HOME/bin:$PATH"
"$TOOLS/aapt2" compile --dir "$ROOT/res" -o "$OUT/resources.zip"
"$TOOLS/aapt2" link -o "$OUT/base.apk" --manifest "$ROOT/AndroidManifest.xml" \
  -I "$ANDROID_JAR" "$OUT/resources.zip"
"$JAVA_HOME/bin/javac" --release 8 -classpath "$ANDROID_JAR" \
  -d "$OUT/classes" "$ROOT/src/com/vuka/racing/MainActivity.java"
"$JAVA_HOME/bin/jar" cf "$OUT/classes.jar" -C "$OUT/classes" .
"$TOOLS/d8" --min-api 26 --lib "$ANDROID_JAR" --output "$OUT/dex" "$OUT/classes.jar"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q "$OUT/unsigned.apk" classes.dex)
"$TOOLS/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
# Disposable, standard Android debug signing. Never a Play Store release key.
KEY="${VUKA_DEBUG_KEYSTORE:-$OUT/debug.keystore}"
if [ ! -f "$KEY" ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEY" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" > "$OUT/keytool.log" 2>&1
fi
"$TOOLS/apksigner" sign --ks "$KEY" --ks-key-alias androiddebugkey \
  --ks-pass pass:android --key-pass pass:android --out "$OUT/app-debug.apk" "$OUT/aligned.apk"
"$TOOLS/apksigner" verify --verbose "$OUT/app-debug.apk"
"$TOOLS/zipalign" -c -v 4 "$OUT/app-debug.apk" > "$OUT/alignment.log"
printf 'APK: %s/app-debug.apk\n' "$OUT"
