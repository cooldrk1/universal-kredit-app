#!/usr/bin/env bash
# Собирает dist/UniversalKredit3-3.1.0.apk. Нужны JDK 17+, Android SDK (ANDROID_HOME) и zip.
set -euo pipefail
cd "$(dirname "$0")"
TOOLS=$(ls -d "$ANDROID_HOME"/build-tools/3[4-9]* | sort -V | tail -1)
JAR=$ANDROID_HOME/platforms/android-34/android.jar
OUT=../dist; W=build
rm -rf $W; mkdir -p $W/classes $W/assets $OUT
cp -r ../app $W/assets/app
"$TOOLS/aapt2" compile --dir res -o $W/res.zip
"$TOOLS/aapt2" link -o $W/base.apk -I "$JAR" --manifest AndroidManifest.xml -A $W/assets $W/res.zip
javac -encoding UTF-8 --release 11 -cp "$JAR" -d $W/classes src/kg/ucredit/mobile/*.java
"$TOOLS/d8" --lib "$JAR" --min-api 24 --output $W $(find $W/classes -name '*.class')
(cd $W && zip -q base.apk classes.dex)
"$TOOLS/zipalign" -f 4 $W/base.apk $W/aligned.apk
# Ключ одноразовый: для обновления старую версию на телефоне нужно сначала удалить
keytool -genkeypair -keystore $W/demo.jks -storepass android -alias demo -dname "CN=Nikolai Pyankov" -keyalg RSA -keysize 2048 -validity 10000 2>/dev/null
"$TOOLS/apksigner" sign --ks $W/demo.jks --ks-pass pass:android --out $OUT/UniversalKredit3-3.1.0.apk $W/aligned.apk
"$TOOLS/apksigner" verify $OUT/UniversalKredit3-3.1.0.apk
echo "Done: dist/UniversalKredit3-3.1.0.apk"
