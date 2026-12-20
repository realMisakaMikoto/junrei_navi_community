#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 4 || ! -f "$1" ]]; then
  echo "Usage: audit-apk-identity.sh <apk> <aapt2> <version-name> <version-code>" >&2
  exit 2
fi

# The app only updates itself to its own package, and phones refuse a package that is not newer.
badging="$("$2" dump badging "$1")"
expected="package: name='cn.anitabi.navigator.community' versionCode='$4' versionName='$3' "
if [[ "$badging" != "$expected"* ]]; then
  echo "The APK is not version $3 ($4) of cn.anitabi.navigator.community" >&2
  exit 1
fi
if grep -q '^application-debuggable' <<< "$badging"; then
  echo "The APK is debuggable" >&2
  exit 1
fi

echo "APK identity audit passed"
