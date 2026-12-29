#!/bin/bash
# On Ubuntu: sudo apt install aapt apksigner zipalign dalvik-exchange libandroid-23-java android-sdk-platform-23 default-jdk-headless
# The first run makes your own signing key, key.jks. Keep it private and never commit it.
# Builds GlassHome.apk with Ubuntu's Android tools: aapt, dalvik-exchange, zipalign, apksigner
set -e; PASS="${GLASSHOME_KEY_PASS:-glasshome}"; cd "$(dirname "$0")"; J=/usr/lib/android-sdk/platforms/android-23/android.jar; rm -rf out; mkdir -p out/gen out/cls
aapt package -f -m -J out/gen -M AndroidManifest.xml -S res -A assets -I $J -0 arsc -0 ttf -0 jpg -F out/a.apk
javac -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath $J -d out/cls $(find src out/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/cls
(cd out && aapt add a.apk classes.dex >/dev/null); zipalign -f -p 4 out/a.apk out/b.apk
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass "$PASS" -alias home -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Glass Home" 2>/dev/null
apksigner sign --ks key.jks --ks-pass pass:"$PASS" --min-sdk-version 26 --out GlassHome.apk out/b.apk; apksigner verify --min-sdk-version 26 -v GlassHome.apk | head -4; ls -l GlassHome.apk
