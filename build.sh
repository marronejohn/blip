#!/bin/bash
# Builds Blip v1.0.x from source. Requires:
#   PATH  : a JDK (javac) and Android build-tools (aapt2, d8, zipalign, apksigner)
#   ANDROID_JAR : path to android.jar (platform API 34)
#   KEYSTORE_PASS : password for blip.keystore (keystore kept outside the repo)
set -e

BT="${BT:-/workspace/toolchain/bt}"
AJ="${ANDROID_JAR:-/workspace/toolchain/platform/android-34/android.jar}"
KS="${KEYSTORE:-blip.keystore}"

: "${KEYSTORE_PASS:?KEYSTORE_PASS must be set}"

rm -rf build unsigned.apk aligned.apk Blip.apk; mkdir -p build/classes build/dex

"$BT/aapt2" compile --dir res -o build/res.zip

"$BT/aapt2" link -o base.apk --manifest AndroidManifest.xml -I "$AJ" build/res.zip \
  --min-sdk-version 26 --target-sdk-version 34 --version-code 8 --version-name 1.0.7 --auto-add-overlay

javac -source 1.8 -target 1.8 -classpath "$AJ" -d build/classes src/au/com/jmarrone/blip/*.java

find build/classes -name '*.class' > /tmp/classlist
"$BT/d8" --release --min-api 26 --output build/dex @/tmp/classlist

cp base.apk unsigned.apk
python3 - <<'PY'
import zipfile
z = zipfile.ZipFile('base.apk')
out = zipfile.ZipFile('unsigned.apk', 'w')
for item in z.namelist():
    if item != 'classes.dex':
        out.writestr(item, z.read(item))
out.writestr('classes.dex', open('build/dex/classes.dex','rb').read())
out.close(); z.close()
PY

"$BT/zipalign" -f 4 unsigned.apk aligned.apk
"$BT/apksigner" sign --ks "$KS" --ks-pass env:KEYSTORE_PASS --key-pass env:KEYSTORE_PASS \
  --ks-key-alias blip --out Blip.apk aligned.apk
"$BT/apksigner" verify --print-certs Blip.apk
echo "Built Blip.apk"
