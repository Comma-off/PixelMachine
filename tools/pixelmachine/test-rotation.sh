#!/usr/bin/env bash
# test-rotation.sh [PixelMachine.apk signed with the test key]
# Moves an installed app from the test key to a throwaway key on the connected emulator, with the script releases use:
# first a small one, then PixelMachine itself.
set -euo pipefail
work=$(mktemp -d)
pkg=com.pixel.machine.rotationtest
tools=$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)
platform=$(find "$ANDROID_HOME/platforms" -name android.jar | sort -V | tail -1)
export TEST_PASSWORD=android RELEASE_STORE_PASSWORD=throwaway-password RELEASE_SIGNER_FILE=$work/signer
keytool -genkeypair -keystore "$work/new.p12" -storetype PKCS12 -alias pixelmachine -keyalg RSA -keysize 4096 -validity 10950 \
  -dname "CN=Throwaway" -storepass:env RELEASE_STORE_PASSWORD -keypass:env RELEASE_STORE_PASSWORD 2>/dev/null
RELEASE_KEYSTORE_B64=$(base64 -w0 < "$work/new.p12"); export RELEASE_KEYSTORE_B64
new=$(keytool -list -v -keystore "$work/new.p12" -storepass:env RELEASE_STORE_PASSWORD 2>/dev/null | awk '/SHA256:/ && !n++ { print $2 }' | tr -d ':' | tr A-F a-f)

built() { # version code: an APK as Gradle leaves it, signed with the test key
  printf '<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="%s" android:versionCode="%s" android:versionName="%s"><uses-sdk android:minSdkVersion="26" android:targetSdkVersion="28"/><permission android:name="%s.OWN" android:protectionLevel="signature"/><uses-permission android:name="%s.OWN"/><application android:hasCode="false" android:debuggable="true"/></manifest>' "$pkg" "$1" "$1" "$pkg" "$pkg" > "$work/AndroidManifest.xml"
  "$tools/aapt2" link -I "$platform" --manifest "$work/AndroidManifest.xml" -o "$work/raw.apk"
  "$tools/zipalign" -f 4 "$work/raw.apk" "$work/built$1.apk"
  "$tools/apksigner" sign --ks keystore/testkey.p12 --ks-type PKCS12 --ks-key-alias testkey --ks-pass env:TEST_PASSWORD "$work/built$1.apk"
}
release() { built "$1"; bash tools/pixelmachine/sign.sh "$work/built$1.apk" "$work/release$1.apk"; }
install() {
  for _ in 1 2 3 4 5; do
    adb install -r "$1" > "$work/log" 2>&1 || true
    grep -v '^$' "$work/log" | tail -1
    grep -q '^Success' "$work/log" && return 0
    # An emulator that is still busy starting can lose its package service for a while.
    grep -qE "Broken pipe|Can't find service|device offline" "$work/log" || return 1
    sleep 30
  done
  return 1
}
check() { # version code
  adb shell dumpsys package "$pkg" | grep -q "versionCode=$1 " || { echo "version $1 is not installed"; exit 1; }
  [ "$(adb shell run-as "$pkg" cat files/save | tr -d '\r')" = "my-save" ] || { echo "the data is gone"; exit 1; }
  echo "ok: version $1 is installed and the data is still there"
}

adb uninstall "$pkg" >/dev/null 2>&1 || true
echo a40da80a59d170caa950cf15c18c454d47a39b26989d8b640ecd745ba71bf5dc > "$RELEASE_SIGNER_FILE"
release 1; install "$work/release1.apk"
adb shell "run-as $pkg sh -c 'mkdir -p files; echo my-save > files/save'"
check 1
release 2; install "$work/release2.apk"; check 2
echo "$new" > "$RELEASE_SIGNER_FILE"
release 3; install "$work/release3.apk"; check 3
release 4; install "$work/release4.apk"; check 4
built 5
if install "$work/built5.apk"; then echo "an APK signed with only the test key replaced the rotated app"; exit 1; fi
check 4
echo "ok: the test key alone can no longer update the app"
echo "$(printf 'f%.0s' {1..64})" > "$RELEASE_SIGNER_FILE"
if bash tools/pixelmachine/sign.sh "$work/built5.apk" "$work/wrong.apk"; then echo "signed with a key the repo does not name"; exit 1; fi
echo "ok: a key the repo does not name is refused"

[ -n "${1:-}" ] || exit 0
app=com.pixel.machine
first() { adb shell dumpsys package "$app" | sed -n 's/^ *firstInstallTime=//p' | head -1; }
adb uninstall "$app" >/dev/null 2>&1 || true
old=$work/pixelmachine.apk
cp "$1" "$old"
if ! adb shell getprop ro.product.cpu.abilist | grep -q arm64; then
  # Without ARM translation Android refuses the native libraries, which signing does not look at.
  zip -qd "$old" 'lib/*'
  "$tools/zipalign" -f 4 "$old" "$work/aligned.apk"
  "$tools/apksigner" sign --ks keystore/testkey.p12 --ks-type PKCS12 --ks-key-alias testkey --ks-pass env:TEST_PASSWORD --out "$old" "$work/aligned.apk"
fi
install "$old"
since=$(first)
echo "$new" > "$RELEASE_SIGNER_FILE"
bash tools/pixelmachine/sign.sh "$old" "$work/app.apk"
sleep 2
install "$work/app.apk"
[ -n "$since" ] && [ "$(first)" = "$since" ] || { echo "PixelMachine was installed afresh"; exit 1; }
if install "$old"; then echo "the test key alone took PixelMachine back"; exit 1; fi
echo "ok: PixelMachine itself moved to the new key in place"
