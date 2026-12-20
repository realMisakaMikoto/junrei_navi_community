#!/usr/bin/env bash
set -euo pipefail

if git ls-files --error-unmatch app/google-services.json >/dev/null 2>&1; then
  echo "This edition does not use Firebase; app/google-services.json must not be tracked" >&2
  exit 1
fi

# Every key belongs to the user and is typed in on the phone. None may reach the repository,
# not even one that its owner calls public.
google_pattern='AIza[0-9A-Za-z_-]{35}'
mapbox_pattern='[ps]k\.eyJ[0-9A-Za-z_-]{20,}'
private_key_pattern='"private_key_id"[[:space:]]*:[[:space:]]*"[0-9a-f]{20,}"|"private_key"[[:space:]]*:[[:space:]]*"-----BEGIN|^-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY'
amap_pattern="(ANITABI_AMAP_(ANDROID_)?API_KEY|AMAP_(WEB_)?API_KEY|AMAP_(WEB_)?KEY|AMAP_SIGNATURE_SECRET|AMAP_SECURITY_JS_CODE)[[:space:]]*[:=][[:space:]]*['\"]?[0-9A-Za-z]{16,}"
release_pattern="REGION_DATA_(URL|BEARER_TOKEN)[[:space:]]*[:=][[:space:]]*['\"]?https?://[^$<{[:space:]]+|REGION_DATA_BEARER_TOKEN[[:space:]]*[:=][[:space:]]*['\"]?[0-9A-Za-z_.-]{16,}"
# Files that are not committed yet count too. Only "nothing found" may pass, not a search that failed.
refuse_matches() {
  local message="$1" status=0
  shift
  git grep --untracked -I -l "$@" || status=$?
  if [[ $status -eq 1 ]]; then return 0; fi
  if [[ $status -eq 0 ]]; then echo "$message" >&2; else echo "The source could not be searched" >&2; fi
  exit 1
}

refuse_matches "A credential pattern was detected in the files above" \
  -E "$google_pattern|$mapbox_pattern|$private_key_pattern|$amap_pattern|$release_pattern" -- . ':(exclude).github/scripts/audit-source-secrets.sh'

refuse_matches "The app must not call the official backend" -F -e 'api.anitabi.afunnypersonlol0.site' -- app

echo "Source credential audit passed"
