#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 2 || ! -f "$1" || ! -f "$2" ]]; then
  echo "Usage: audit-apk-signature.sh <apk> <apksigner>" >&2
  exit 2
fi

apk="$1"
apksigner="$2"
# The public SHA-256 of the community edition's own certificate. It is not the official app's, and it
# can never change once an APK is out: phones only accept updates signed by the same one.
certificate_file="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)/release-certificate.sha256"
expected_sha256="$(tr -d '[:space:]' < "$certificate_file")"
if [[ ! "$expected_sha256" =~ ^[0-9a-f]{64}$ ]]; then
  echo "Record the release certificate's SHA-256 in .github/release-certificate.sha256 first; see docs/BUILD.md" >&2
  exit 1
fi
report="$(mktemp)"
trap 'rm -f "$report"' EXIT

"$apksigner" verify --verbose --print-certs "$apk" > "$report"
cat "$report"

if ! grep -Fqx 'Number of signers: 1' "$report"; then
  echo "Release APK must have exactly one signer" >&2
  exit 1
fi

actual_sha256="$(
  sed -n -E 's/^(Signer #[0-9]+:?|V[0-9.]+ Signer:) certificate SHA-256 digest: //p' "$report" |
    tr 'A-F' 'a-f' |
    LC_ALL=C sort -u
)"
if [[ "$(printf '%s\n' "$actual_sha256" | grep -c .)" -ne 1 ]]; then
  echo "Release APK certificate digest is missing or ambiguous" >&2
  exit 1
fi
if [[ "$actual_sha256" != "$expected_sha256" ]]; then
  echo "Release APK signer does not match the fixed public certificate" >&2
  exit 1
fi
if ! grep -Eq '^(Signer #[0-9]+ certificate public key algorithm|V[0-9.]+ Signer: key algorithm): RSA$' "$report"; then
  echo "Release APK signer must use RSA" >&2
  exit 1
fi
if ! grep -Eq '^(Signer #[0-9]+ certificate key size \(bits\)|V[0-9.]+ Signer: key size \(bits\)): 4096$' "$report"; then
  echo "Release APK signer must use a 4096-bit key" >&2
  exit 1
fi

echo "Release APK fixed-signature audit passed"
