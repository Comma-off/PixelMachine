#!/usr/bin/env bash
# sign.sh <built.apk> <signed.apk>: signs with the key keystore/release-signer.sha256 names.
# Gradle signs every build with Android's public test key. Once the file names PixelMachine's own key, the test key
# vouches for it (key rotation), so installs signed with the test key update without losing their data.
set -euo pipefail
in=$1 out=$2
repo=$(pwd)
signer_file=${RELEASE_SIGNER_FILE:-$repo/keystore/release-signer.sha256}
test_key=$repo/keystore/testkey.p12
fail() { echo "::error::$*" >&2; exit 1; }
tools=$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -1)
fingerprint() { # keystore, alias, name of the variable with its password
  LC_ALL=C keytool -J-Duser.language=en -list -v -keystore "$1" -storepass:env "$3" -alias "$2" 2>/dev/null \
    | awk '/SHA256:/ && !n++ { print $2 }' | tr -d ':' | tr 'A-F' 'a-f'
}
signers() { "$tools/apksigner" verify --print-certs "$@" | sed -n 's/^.*certificate SHA-256 digest: //p' | sort -u; }

export TEST_PASSWORD=android
want=$(tr -d '[:space:]' < "$signer_file")
old=$(fingerprint "$test_key" testkey TEST_PASSWORD)
[ -n "$old" ] || fail "could not read the test key"
if [ "$want" = "$old" ]; then
  cp "$in" "$out"
else
  [ -n "${RELEASE_KEYSTORE_B64:-}" ] && [ -n "${RELEASE_STORE_PASSWORD:-}" ] || fail "the release key is not in GitHub's secrets: run tools/release/make-release-key.sh"
  work=$(mktemp -d)
  trap 'rm -rf "$work"' EXIT
  ( umask 077; base64 -d <<<"$RELEASE_KEYSTORE_B64" > "$work/release.p12" )
  [ "$(fingerprint "$work/release.p12" pixelmachine RELEASE_STORE_PASSWORD)" = "$want" ] || fail "the key in GitHub's secrets is not the one $signer_file names"
  old_key=(--ks "$test_key" --ks-type PKCS12 --ks-key-alias testkey --ks-pass env:TEST_PASSWORD --key-pass env:TEST_PASSWORD)
  new_key=(--ks "$work/release.p12" --ks-type PKCS12 --ks-key-alias pixelmachine --ks-pass env:RELEASE_STORE_PASSWORD --key-pass env:RELEASE_STORE_PASSWORD)
  # Anyone has the test key, so there is no way back to it. It keeps its say in permissions: without that Android sees the
  # one the app declares for its own receivers as another app's, and refuses the update (INSTALL_FAILED_DUPLICATE_PERMISSION).
  "$tools/apksigner" rotate --out "$work/lineage" \
    --old-signer "${old_key[@]}" --set-installed-data true --set-shared-uid false --set-permission true --set-rollback false --set-auth false \
    --new-signer "${new_key[@]}"
  # Android 8 knows no rotation and keeps checking the test key.
  "$tools/apksigner" sign "${old_key[@]}" --next-signer "${new_key[@]}" --lineage "$work/lineage" --rotation-min-sdk-version 28 \
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false --out "$out" "$in"
  "$tools/apksigner" verify "$out"
  [ "$(signers --max-sdk-version 27 "$out")" = "$old" ] || fail "Android 8 would not see the test key"
fi
got=$(signers --min-sdk-version 28 "$out")
[ "$got" = "$want" ] || fail "the APK is signed by $got, not by $want"
