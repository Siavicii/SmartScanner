#!/usr/bin/env bash
# Manual release build without Gradle (sandbox/CI fallback).
# Requires: JDK 17, Android SDK platform 35 + build-tools 35, kotlinc.
# Env: JAVA_HOME, ANDROID_HOME, KOTLINC_HOME
set -euo pipefail
cd "$(dirname "$0")"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$ANDROID_HOME/build-tools/35.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
OUT=app/build/manual
rm -rf "$OUT"; mkdir -p "$OUT/res" "$OUT/classes"
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$ANDROID_JAR" \
  --manifest app/src/main/AndroidManifest.xml -A app/src/main/assets \
  --java "$OUT/gen" --min-sdk-version 26 --target-sdk-version 35 \
  --version-code 6 --version-name 2.1.0 "$OUT/res.zip"
mkdir -p "$OUT/gen-classes"
"$JAVA_HOME/bin/javac" -classpath "$ANDROID_JAR:$OUT/gen-classes" -d "$OUT/gen-classes" $(find "$OUT/gen" -name "*.java")
"$KOTLINC_HOME/bin/kotlinc" -classpath "$ANDROID_JAR:$OUT/gen-classes" -jvm-target 17 \
  -d "$OUT/classes" \
  app/src/main/java/com/smartscanner/app/*.kt
# R8 shrink/obfuscate is handled by Gradle release builds; manual build uses d8.
cp -r "$OUT/gen-classes/." "$OUT/classes/"
(cd "$OUT/classes" && jar cf ../classes.jar .)
"$BT/d8" --release --min-api 26 --lib "$ANDROID_JAR" \
  --output "$OUT" "$OUT/classes.jar" "$KOTLINC_HOME/lib/kotlin-stdlib.jar"
cd "$OUT"
zip -q base.apk classes.dex
"$BT/zipalign" -f 4 base.apk aligned.apk
# Signing credentials from keystore.properties (git-ignored)
STORE_FILE=$(grep '^storeFile=' ../../../../keystore.properties | cut -d= -f2-)
STORE_PASS=$(grep '^storePassword=' ../../../../keystore.properties | cut -d= -f2-)
KEY_ALIAS=$(grep '^keyAlias=' ../../../../keystore.properties | cut -d= -f2-)
KEY_PASS=$(grep '^keyPassword=' ../../../../keystore.properties | cut -d= -f2-)
"$BT/apksigner" sign --ks "$STORE_FILE" --ks-pass "pass:$STORE_PASS" \
  --ks-key-alias "$KEY_ALIAS" --key-pass "pass:$KEY_PASS" \
  --out SmartScanner-v2.1.0.apk aligned.apk
"$BT/apksigner" verify --verbose SmartScanner-v2.1.0.apk
ls -lh SmartScanner-v2.1.0.apk
