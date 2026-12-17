#!/usr/bin/env bash
# Makes PixelMachine's own signing key on your computer and puts an encrypted copy in the GitHub environment that
# publishes releases. Safe to run again: it uses the key it made before.
set -euo pipefail

REPO=Comma-off/PixelMachine
ENVIRONMENT=release
ALIAS=pixelmachine
OUT=${DROIDDECK_KEY_DIR:-$HOME/pixelmachine-release-key}
here=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$here/../.." && pwd)

die() { echo "error: $*" >&2; exit 1; }
command -v keytool >/dev/null || die "keytool not found: install Java 17 or newer (Ubuntu and WSL: sudo apt install openjdk-17-jdk-headless)"
command -v gh >/dev/null || die "gh not found: install it from https://cli.github.com"
gh auth status >/dev/null 2>&1 || die "gh is not logged in: run gh auth login"
case "$OUT" in "$repo"|"$repo"/*) die "the key must not be made inside the repo" ;; esac
current=$(tr -d '[:space:]' < "$repo/keystore/release-signer.sha256")

umask 077
mkdir -p "$OUT"
KS="$OUT/pixelmachine-release.p12"
PW="$OUT/password.txt"
if [ -s "$KS" ]; then
  [ -s "$PW" ] || die "$KS is there without its password.txt"
  echo "Using the key already in $OUT"
else
  pw=$(head -c 60 /dev/urandom | base64 | tr -d '/+=\n')
  pw=${pw:0:48}
  [ ${#pw} -ge 40 ] || die "could not make a password"
  printf '%s\n' "$pw" > "$PW"
  KS_PW=$pw keytool -genkeypair -keystore "$KS" -storetype PKCS12 -alias "$ALIAS" \
    -keyalg RSA -keysize 4096 -validity 10950 -dname "CN=PixelMachine" \
    -storepass:env KS_PW -keypass:env KS_PW >/dev/null 2>&1 || die "keytool could not make the key"
fi
KS_PW=$(tr -d '\r\n' < "$PW")
export KS_PW
listing=$(LC_ALL=C keytool -J-Duser.language=en -list -v -keystore "$KS" -storepass:env KS_PW -alias "$ALIAS") || die "could not open the key with its password"
SHA=$(awk '/SHA256:/ && !n++ { print $2 }' <<<"$listing" | tr -d ':' | tr 'A-F' 'a-f')
[[ $SHA =~ ^[0-9a-f]{64}$ ]] || die "could not read the key's certificate digest"

# Only main may use the key, and only after you approve the release.
me=$(gh api user --jq .id)
gh api -X PUT "repos/$REPO/environments/$ENVIRONMENT" --input - >/dev/null <<EOF || die "could not protect the GitHub environment '$ENVIRONMENT'"
{"reviewers": [{"type": "User", "id": $me}], "prevent_self_review": false,
 "deployment_branch_policy": {"protected_branches": false, "custom_branch_policies": true}}
EOF
policies="repos/$REPO/environments/$ENVIRONMENT/deployment-branch-policies"
if ! gh api "$policies" --jq '.branch_policies[].name' | grep -qx main; then
  gh api -X POST "$policies" -f name=main >/dev/null || die "could not limit '$ENVIRONMENT' to main"
fi

base64 < "$KS" | tr -d '\n' | gh secret set RELEASE_KEYSTORE_B64 --env "$ENVIRONMENT" -R "$REPO" >/dev/null
printf '%s' "$KS_PW" | gh secret set RELEASE_STORE_PASSWORD --env "$ENVIRONMENT" -R "$REPO" >/dev/null
unset KS_PW

if [ "$SHA" != "$current" ]; then printf '%s\n' "$SHA" > "$repo/keystore/next-signer.sha256"; fi
cat <<EOF

PixelMachine's signing key is made, and GitHub has an encrypted copy.

  Key:          $KS
  Password:     $PW
  Fingerprint:  $SHA   (public)

Now:
  1. Back up the folder $OUT (both files) to two safe places. Never share it.
  2. Commit the fingerprint, and nothing else:
       git add keystore/next-signer.sha256
       git commit -m "Add the fingerprint of PixelMachine's own key"
       git push
EOF
