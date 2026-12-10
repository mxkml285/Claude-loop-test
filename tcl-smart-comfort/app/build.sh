#!/bin/bash
# Builds Smart Comfort without Gradle: tests on the Mac, then aapt2 + javac + d8 + apksigner.
# Player library: Media3 ExoPlayer (libs.txt, pinned by SHA-256, downloaded once into libs/), shrunk with R8.
# Needs: JDK, Android SDK with platforms;android-34 and build-tools;34.0.0 (ANDROID_HOME).
set -euo pipefail
# d8 8.2 cannot read inner classes compiled by javac 27; use JDK 17.
export JAVA_HOME=${JAVA_HOME_17:-/opt/homebrew/opt/openjdk@17} PATH=${JAVA_HOME_17:-/opt/homebrew/opt/openjdk@17}/bin:$PATH
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}
BT="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
B=build
rm -rf "$B"; mkdir -p "$B/classes" "$B/dex" "$B/test" "$B/res" "$B/gen"

# 0. Libraries (only the first build needs the internet).
mkdir -p libs "$B/jars"
while read -r sum path; do
  f="libs/$(basename "$path")"
  case "$path" in com/*) repo=https://repo1.maven.org/maven2 ;; *) repo=https://dl.google.com/dl/android/maven2 ;; esac
  [ -f "$f" ] || curl -fsSL "$repo/$path" -o "$f"
  [ "$(shasum -a 256 "$f" | cut -c1-64)" = "$sum" ] || { echo "Prüfsumme falsch: $f"; exit 1; }
  case "$f" in
    *.aar) unzip -qp "$f" classes.jar > "$B/jars/$(basename "$f" .aar).jar" ;;
    *) cp "$f" "$B/jars/" ;;
  esac
done < libs.txt
CP=$(ls "$B"/jars/*.jar | tr '\n' ':')

# 1. Plan and Huberman list tests (plain Java on the Mac).
javac -d "$B/test" src/de/smartcomfort/app/Schedule.java test/de/smartcomfort/app/ScheduleTest.java
java -cp "$B/test" de.smartcomfort.app.ScheduleTest
javac -d "$B/test" src/de/smartcomfort/app/HubermanList.java test/de/smartcomfort/app/HubermanListTest.java
java -cp "$B/test" de.smartcomfort.app.HubermanListTest

# 2. Resources and manifest.
"$BT/aapt2" compile --dir res -o "$B/res/res.zip"
"$BT/aapt2" link -o "$B/unsigned.apk" -I "$JAR" --manifest AndroidManifest.xml \
  --java "$B/gen" "$B/res/res.zip"

# 3. Code.
javac --release 11 -Xlint:-options -classpath "$JAR:$CP" -d "$B/classes" $(find src "$B/gen" -name '*.java')
(cd "$B/classes" && jar cf ../app.jar .)
java -cp "$BT/lib/d8.jar" com.android.tools.r8.R8 --release --min-api 30 --lib "$JAR" \
  --pg-conf proguard.txt --output "$B/dex" "$B/app.jar" "$B"/jars/*.jar
(cd "$B/dex" && zip -q ../unsigned.apk classes.dex)

# 4. Align and sign (local debug key, created once).
"$BT/zipalign" -f 4 "$B/unsigned.apk" "$B/aligned.apk"
KS=${KEYSTORE:-$HOME/.android/smartcomfort-debug.keystore}
if [ ! -f "$KS" ]; then
  mkdir -p "$(dirname "$KS")"
  keytool -genkeypair -keystore "$KS" -storepass android -keypass android -alias probe \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Smart Comfort Debug" >/dev/null
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --out "$B/smartcomfort.apk" "$B/aligned.apk" 2>/dev/null
echo "OK: $B/smartcomfort.apk"
