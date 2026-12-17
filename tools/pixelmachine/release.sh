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
signer=$(tr -d '[:space:]' < keystore/release-signer.sha256)
bash "$(dirname "$0")/sign.sh" "${apks[0]}" "$apk"
if [ "$signer" = a40da80a59d170caa950cf15c18c454d47a39b26989d8b640ecd745ba71bf5dc ]; then
  flags+=(--prerelease)
  signed="It is signed with Android's public test key, so Android cannot tell this APK from one somebody else built. Only install it from this page or from the app's update page."
else
  signed="Signed with PixelMachine's own key."
fi
news=tools/pixelmachine/whats-new.txt
python3 tools/pixelmachine/catalog.py "$apk" --tag "$tag" --version "$version" --code "$code" \
  --signer "$signer" --repo "$GITHUB_REPOSITORY" --commit "$sha" --news "$news" > out/catalog.json
note="$(tail -n +2 "$news")

Made for Google Tensor and PowerVR phones, and tried on a Pixel 11 Pro. Other phones are untested. Install steps are in the [README](https://github.com/$GITHUB_REPOSITORY#install). Built from [${sha:0:7}](https://github.com/$GITHUB_REPOSITORY/commit/$sha).

$signed"
( cd out && sha256sum "PixelMachine-$version.apk" > SHA256SUMS.txt )
gh release create "$tag" -R "$GITHUB_REPOSITORY" --target "$sha" "${flags[@]}" --title "PixelMachine $version" --notes "$note" "${files[@]}"
