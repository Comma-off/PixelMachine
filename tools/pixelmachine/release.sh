#!/usr/bin/env bash
# Signs the built APK, then publishes it with the catalog the in-app updater reads.
set -euo pipefail
sha=${RELEASE_SHA:-$GITHUB_SHA}
flags=()
version=$(sed -n 's/^ *versionName "\(.*\)"$/\1/p' app/build.gradle)
code=$(sed -n 's/^ *versionCode \([0-9]*\)$/\1/p' app/build.gradle)
tag="v$version"
if gh release view "$tag" -R "$GITHUB_REPOSITORY" >/dev/null 2>&1; then
  echo "::error::$tag already exists: raise versionName and versionCode in app/build.gradle first"
  exit 1
fi
apks=(in/*.apk)
[ "${#apks[@]}" = 1 ] && [ -f "${apks[0]}" ] || { echo "::error::expected one built APK"; exit 1; }
mkdir -p out
apk="out/PixelMachine-$version.apk"
files=("$apk" out/SHA256SUMS.txt out/catalog.json)
tools=$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)

if [ -n "${RELEASE_KEYSTORE_B64:-}" ]; then
  key="$RUNNER_TEMP/release.p12"
  trap 'rm -f "$key"' EXIT
  ( umask 077; base64 -d <<<"$RELEASE_KEYSTORE_B64" > "$key" )
  "$tools/apksigner" sign --ks "$key" --ks-type PKCS12 --ks-key-alias pixelmachine \
    --ks-pass env:RELEASE_STORE_PASSWORD --key-pass env:RELEASE_STORE_PASSWORD \
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --out "$apk" "${apks[0]}"
  signed="Signed with PixelMachine's release key."
else
  cp "${apks[0]}" "$apk"
  flags+=(--prerelease)
  signed="It is signed with Android's public test key, so Android cannot tell this APK from one somebody else built. Only install it from this page or from the app's Updates page."
fi
signer=$("$tools/apksigner" verify --print-certs "$apk" | sed -n 's/^.*certificate SHA-256 digest: //p' | head -1)
if [ "$signer" != "$(tr -d '[:space:]' < keystore/release-signer.sha256)" ]; then
  echo "::error::keystore/release-signer.sha256 does not name the key that signed this APK"
  exit 1
fi
news=tools/pixelmachine/whats-new.txt
python3 tools/pixelmachine/catalog.py "$apk" --tag "$tag" --version "$version" --code "$code" \
  --signer "$signer" --repo "$GITHUB_REPOSITORY" --commit "$sha" --news "$news" > out/catalog.json
note="$(tail -n +2 "$news")

Made for Google Tensor and PowerVR phones, and tried on a Pixel 11 Pro. Other phones are untested. Install steps are in the [README](https://github.com/$GITHUB_REPOSITORY#install). Built from [${sha:0:7}](https://github.com/$GITHUB_REPOSITORY/commit/$sha).

$signed"
( cd out && sha256sum "PixelMachine-$version.apk" > SHA256SUMS.txt )
gh release create "$tag" -R "$GITHUB_REPOSITORY" --target "$sha" "${flags[@]}" --title "PixelMachine $version" --notes "$note" "${files[@]}"
