#!/usr/bin/env bash
# Prepare signed assets locally. This script never publishes or moves a tag.
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."
keydir="${SHIROOS_KEY_DIR:-$HOME/.android/shiroos-local}"
tools="${SHIROOS_BUILD_TOOLS:-${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/35.0.0}"
version="$(sed -n "s/^ *versionName '\([^']*\)'$/\1/p" app/build.gradle)"
code="$(sed -n 's/^ *versionCode \([0-9]*\)$/\1/p' app/build.gradle)"
[[ "$version" =~ ^[0-9]{1,4}\.[0-9]{1,4}\.[0-9]{1,4}$ && "$code" =~ ^[0-9]+$ ]]
[[ -s "$keydir/test.p12" && -s "$keydir/test.pass" ]] || { echo "Missing ShiroOS signing inputs" >&2; exit 1; }
unset STRADAOS_KEYSTORE STRADAOS_KEY_PASSWORD STRADAOS_KEYSTORE_PASSWORD STRADAOS_KEY_ALIAS
"${GRADLE_BIN:-./gradlew}" :app:assembleRelease
name="ShiroOS-$version.apk"
dir="build/shiro/v$version"
mkdir -p "$dir"
apk="$dir/$name"
"$tools/apksigner" sign --ks "$keydir/test.p12" --ks-pass "file:$keydir/test.pass" --v4-signing-enabled false \
    --out "$apk" "app/build/outputs/apk/release/$name"
pin="$(sed -n 's/.*CERT_SHA256 = "\([a-f0-9]*\)";/\1/p' app/src/main/java/com/stradaos/launcher/Updates.java)"
cert="$("$tools/apksigner" verify --print-certs "$apk" | sed -n 's/^Signer #[0-9]* certificate SHA-256 digest: //p')"
[[ ${#pin} == 64 && "$pin" == "$cert" ]] || { echo "Unexpected signing certificate" >&2; exit 1; }
metadata="$("$tools/aapt" dump badging "$apk")"
[[ "$metadata" == *"package: name='com.shiroos.launcher' versionCode='$code' versionName='$version'"* && "$metadata" != *"application-debuggable"* ]]
if unzip -Z1 "$apk" | grep -Ei '\.(jks|p12|keystore|pass|password)$'; then exit 1; fi
python3 - "$version" "$dir" <<'PY'
import json, pathlib, sys
version, directory = sys.argv[1:]
data = json.loads(pathlib.Path('update.json').read_text())
base = 'https://github.com/KhrisnaIndrawan/ShiroOS/releases'
if (data['version'] != version or not data['notes'].strip()
        or data['url'] != f'{base}/tag/v{version}'
        or data['apk'] != f'{base}/download/v{version}/ShiroOS-{version}.apk'):
    sys.exit('Check version, notes and URLs in update.json')
pathlib.Path(directory, 'update.json').write_bytes(pathlib.Path('update.json').read_bytes())
PY
cd "$dir"
shasum -a 256 "$name" > "$name.sha256"
shasum -a 256 -c "$name.sha256"
# The first ShiroOS build (2.53.0) requested the upstream filename.
cp "$name" "StradaOS-$version.apk"
echo "Prepared $dir ($code) with signer $cert"
