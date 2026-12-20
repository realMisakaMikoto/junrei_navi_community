#!/usr/bin/env bash
set -euo pipefail

if [[ ($# -ne 1 && $# -ne 2) || ! -f "$1" ]]; then
  echo "Usage: audit-apk.sh <apk> [expected-region-data-sha256]" >&2
  exit 2
fi

apk="$1"
expected_region_sha256="${2:-}"
if [[ $# -eq 2 && ! "$expected_region_sha256" =~ ^[0-9a-f]{64}$ ]]; then
  echo "Expected region-data SHA-256 must be 64 lowercase hexadecimal characters" >&2
  exit 2
fi

audit_dir="$(mktemp -d)"
trap 'rm -rf "$audit_dir"' EXIT

if command -v unzip >/dev/null 2>&1; then
  unzip -qq -o "$apk" -d "$audit_dir"
elif command -v python3 >/dev/null 2>&1; then
  python3 -m zipfile -e "$apk" "$audit_dir"
else
  echo "APK audit requires unzip or Python 3" >&2
  exit 2
fi

# The compiled manifest and some resources store text in two bytes a character, which the patterns below
# would not see. This copy without the zero bytes lies beside them.
find "$audit_dir" -type f \( -name '*.xml' -o -name 'resources.arsc' \) -exec cat {} + | LC_ALL=C tr -d '\000' \
  > "$audit_dir/manifest-and-resources-as-text"

refuse() {
  local description="$1" pattern="$2"
  if LC_ALL=C grep -a -E -r -q -- "$pattern" "$audit_dir"; then
    # File names only: the match itself may be a credential.
    echo "$description found in the APK:" >&2
    LC_ALL=C grep -a -E -r -l -- "$pattern" "$audit_dir" | sed -n '1,20p' >&2
    exit 1
  fi
}

# This edition has no server of its own and reports to nobody: the phone asks the services directly
# with the user's own keys, so neither the official backend nor anybody's key may ship.
refuse 'The official backend' 'api\.anitabi\.afunnypersonlol0\.site'
refuse 'Firebase' 'com/google/firebase/(FirebaseApp|auth|crashlytics|analytics|appcheck)|firebaseio\.com|firebaseinstallations\.googleapis\.com'
refuse 'A Google key' 'AIza[0-9A-Za-z_-]{35}'
refuse 'A Mapbox token' '[ps]k\.eyJ[0-9A-Za-z_-]{20,}'
refuse 'A server credential or private key' '"type": ?"service_account"|"private_key" ?:|ANITABI_STORE_PASSWORD|ANITABI_KEY_PASSWORD|GOOGLE_SERVICE_ACCOUNT_JSON|AMAP_WEB_API_KEY|AMAP_WEB_KEY|AMAP_SIGNATURE_SECRET|AMAP_SECURITY_JS_CODE|BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY'

# Of the map companies' SDKs only AMap's location SDK ships (com/amap/api/location, com/amap/api/fence,
# com/amap/location, com/autonavi/aps, com/loc).
refuse 'A retired endpoint or a map SDK' 'api\.openrouteservice\.org|api\.heigit\.org|tiles\.openfreemap\.org|organicmaps|com/google/android/libraries/navigation|com/amap/api/(maps|mapcore|navi|services|trace|offlineservice|col)|com/autonavi/(amap|ae|base|mapcore)'

for endpoint in routes.googleapis.com restapi.amap.com api.transitous.org api.mapbox.com; do
  if ! LC_ALL=C grep -a -F -r -q -- "$endpoint" "$audit_dir"; then
    echo "The direct endpoint $endpoint is missing from the APK" >&2
    exit 1
  fi
done

if find "$audit_dir" -type f \( -iname '*.jks' -o -iname '*.keystore' -o -iname '*.p12' -o -iname '*.pem' -o -iname '*.key' \) -print -quit | grep -q .; then
  echo "A key or keystore file was packaged in the APK" >&2
  exit 1
fi

if [[ -n "$expected_region_sha256" ]]; then
  region_asset="$audit_dir/assets/approved_regions/territory_regions_v1.json"
  if [[ ! -f "$region_asset" ]]; then
    echo "The approved production region asset is missing from the APK" >&2
    exit 1
  fi
  actual_region_sha256="$(sha256sum "$region_asset" | cut -d ' ' -f 1)"
  if [[ "$actual_region_sha256" != "$expected_region_sha256" ]]; then
    echo "The packaged region asset does not match the protected SHA-256" >&2
    exit 1
  fi
fi

echo "APK content audit passed"
