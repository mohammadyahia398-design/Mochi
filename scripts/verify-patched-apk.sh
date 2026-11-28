#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 4 ]]; then
  echo "Usage: $0 ORIGINAL_APK PATCHED_APK MOCHI_APK base|split" >&2
  exit 2
fi

ORIGINAL=$1
PATCHED=$2
MOCHI_APK=$3
MODE=$4
AAPT=${AAPT:-}

[[ -x "$AAPT" ]] || { echo "AAPT must point to Android SDK build-tools aapt." >&2; exit 2; }
[[ -f "$ORIGINAL" && -f "$PATCHED" && -f "$MOCHI_APK" ]] || {
  echo "Original, patched and MOCHI APK files must all exist." >&2
  exit 2
}
[[ "$MODE" == "base" || "$MODE" == "split" ]] || exit 2

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

package_name() {
  "$AAPT" dump badging "$1" |
    sed -nE "s/^package: name='([^']+)'.*/\1/p" |
    head -n 1
}

original_package=$(package_name "$ORIGINAL")
patched_package=$(package_name "$PATCHED")
module_package=$(package_name "$MOCHI_APK")

[[ "$original_package" == "com.instagram.android" ]] || {
  echo "Original APK is not Instagram: $original_package" >&2; exit 1;
}
[[ "$patched_package" == "$original_package" ]] || {
  echo "Patched package ID changed: $original_package -> $patched_package" >&2; exit 1;
}
[[ "$module_package" == "com.mochi.app" ]] || {
  echo "Unexpected embedded module package: $module_package" >&2; exit 1;
}

extract_permissions() {
  "$AAPT" dump permissions "$1" |
    sed -nE "s/.*uses-permission(-sdk-[0-9]+)?: name='([^']+)'.*/\2/p" |
    sort -u
}

extract_permissions "$ORIGINAL" > "$tmp/original.permissions"
extract_permissions "$PATCHED" > "$tmp/patched.permissions"
comm -13 "$tmp/original.permissions" "$tmp/patched.permissions" > "$tmp/new.permissions"
if [[ -s "$tmp/new.permissions" ]]; then
  echo "SECURITY FAILURE: the patched APK adds Android permissions:"
  cat "$tmp/new.permissions"
  exit 1
fi

debuggable_state() {
  if "$AAPT" dump badging "$1" | grep -q '^application-debuggable$'; then
    printf 'true'
  else
    printf 'false'
  fi
}
[[ "$(debuggable_state "$ORIGINAL")" == "$(debuggable_state "$PATCHED")" ]] || {
  echo "SECURITY FAILURE: patched debuggable state differs from original." >&2; exit 1;
}

cleartext_state() {
  "$AAPT" dump xmltree "$1" AndroidManifest.xml |
    sed -nE '/android:usesCleartextTraffic/ s/.*android:usesCleartextTraffic[^=]*=//p' |
    head -n 1
}
[[ "$(cleartext_state "$ORIGINAL")" == "$(cleartext_state "$PATCHED")" ]] || {
  echo "SECURITY FAILURE: usesCleartextTraffic changed during patching." >&2; exit 1;
}

if [[ "$MODE" == "base" ]]; then
  if "$AAPT" dump xmltree "$PATCHED" AndroidManifest.xml | grep -q 'LSPatchDocumentsProvider'; then
    echo "SECURITY FAILURE: unexpected LSPatch DocumentsProvider was injected." >&2
    exit 1
  fi

  mapfile -t embedded_modules < <(unzip -Z1 "$PATCHED" | grep -E '^assets/lspatch/modules/[^/]+\.apk$' | sort)
  [[ ${#embedded_modules[@]} -eq 1 ]] || {
    echo "SECURITY FAILURE: expected exactly one embedded module; found ${#embedded_modules[@]}." >&2
    exit 1
  }
  [[ "${embedded_modules[0]}" == "assets/lspatch/modules/${module_package}.apk" ]] || {
    echo "SECURITY FAILURE: unexpected embedded module: ${embedded_modules[0]}" >&2
    exit 1
  }

  unzip -p "$PATCHED" assets/lspatch/config.json > "$tmp/config.json"
  python3 - "$tmp/config.json" <<'PY'
import json
import sys

with open(sys.argv[1], "r", encoding="utf-8") as stream:
    config = json.load(stream)

checks = {
    "useManager": False,
    "debuggable": False,
    "sigBypassLevel": 0,
    "injectDex": False,
    "injectDocumentsProvider": False,
    "declareFakeSignature": False,
}
for key, expected in checks.items():
    actual = config.get(key, False if isinstance(expected, bool) else None)
    if actual != expected:
        raise SystemExit(f"SECURITY FAILURE: config {key}={actual!r}, expected {expected!r}")

if config.get("addedPermissions") not in (None, []):
    raise SystemExit("SECURITY FAILURE: loader config contains added permissions.")
if config.get("gmsReplacementPackage") not in (None, ""):
    raise SystemExit("SECURITY FAILURE: GMS traffic redirection is enabled.")
if config.get("managerPackageName") not in (None, ""):
    raise SystemExit("SECURITY FAILURE: manager package is configured.")
PY
fi

echo "APK verification passed: $patched"
