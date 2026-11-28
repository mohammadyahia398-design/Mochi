#!/usr/bin/env bash
set -euo pipefail

usage() {
  echo "Usage: $0 LSPATCH_JAR MOCHI_APK OUTPUT_DIR INSTAGRAM_BASE_APK [INSTAGRAM_SPLIT_APK ...]" >&2
  exit 2
}

[[ $# -ge 4 ]] || usage

LSPATCH_JAR=$1
MOCHI_APK=$2
OUTPUT_DIR=$3
shift 3
BASE_APK=$1
shift

for file in "$LSPATCH_JAR" "$MOCHI_APK" "$BASE_APK" "$@"; do
  [[ -f "$file" ]] || { echo "Missing input file: $file" >&2; exit 2; }
done

command -v java >/dev/null
command -v unzip >/dev/null
AAPT=${AAPT:-}
if [[ -z "$AAPT" || ! -x "$AAPT" ]]; then
  echo "Set AAPT to the Android SDK build-tools aapt executable." >&2
  exit 2
fi

package_name() {
  "$AAPT" dump badging "$1" |
    sed -nE "s/^package: name='([^']+)'.*/\1/p" |
    head -n 1
}

[[ "$(package_name "$MOCHI_APK")" == "com.mochi.app" ]] || {
  echo "The embedded module must be the MOCHI app (com.mochi.app)." >&2
  exit 2
}
if "$AAPT" dump badging "$MOCHI_APK" | grep -q '^application-debuggable
[[ "$(package_name "$BASE_APK")" == "com.instagram.android" ]] || {
  echo "The first target APK must be Instagram's base APK." >&2
  exit 2
}
for split in "$@"; do
  [[ "$(package_name "$split")" == "com.instagram.android" ]] || {
    echo "A supplied split is not an Instagram APK: $split" >&2
    exit 2
  }
done

if [[ -e "$OUTPUT_DIR" ]] && [[ -n "$(find "$OUTPUT_DIR" -mindepth 1 -maxdepth 1 -print -quit)" ]]; then
  echo "Output directory must be empty: $OUTPUT_DIR" >&2
  exit 2
fi
mkdir -p "$OUTPUT_DIR"

# Explicitly disable signature bypass. Do not add manager mode, extra permissions,
# cleartext traffic, DocumentsProvider, GMS redirection, fake signatures or dex injection.
java -jar "$LSPATCH_JAR" \
  --output "$OUTPUT_DIR" \
  --sigbypasslv 0 \
  --embed "$MOCHI_APK" \
  "$BASE_APK" "$@"

verify_one() {
  local source=$1
  local mode=$2
  local base
  base=$(basename "${source%.*}")
  shopt -s nullglob
  local outputs=( "$OUTPUT_DIR/${base}-"*-lspatched.apk )
  [[ ${#outputs[@]} -eq 1 ]] || {
    echo "Expected exactly one patched output for $source; found ${#outputs[@]}." >&2
    exit 1
  }
  AAPT="$AAPT" bash "$(dirname "$0")/verify-patched-apk.sh" \
    "$source" "${outputs[0]}" "$MOCHI_APK" "$mode"
}

verify_one "$BASE_APK" base
for split in "$@"; do
  verify_one "$split" split
done

echo "Verified: patched Instagram APK set contains only MOCHI, adds no Android permissions, and keeps signature bypass disabled."
; then
  echo "The embedded MOCHI module must be a non-debuggable release APK." >&2
  exit 2
}
[[ "$(package_name "$BASE_APK")" == "com.instagram.android" ]] || {
  echo "The first target APK must be Instagram's base APK." >&2
  exit 2
}
for split in "$@"; do
  [[ "$(package_name "$split")" == "com.instagram.android" ]] || {
    echo "A supplied split is not an Instagram APK: $split" >&2
    exit 2
  }
done

if [[ -e "$OUTPUT_DIR" ]] && [[ -n "$(find "$OUTPUT_DIR" -mindepth 1 -maxdepth 1 -print -quit)" ]]; then
  echo "Output directory must be empty: $OUTPUT_DIR" >&2
  exit 2
fi
mkdir -p "$OUTPUT_DIR"

# Explicitly disable signature bypass. Do not add manager mode, extra permissions,
# cleartext traffic, DocumentsProvider, GMS redirection, fake signatures or dex injection.
java -jar "$LSPATCH_JAR" \
  --output "$OUTPUT_DIR" \
  --sigbypasslv 0 \
  --embed "$MOCHI_APK" \
  "$BASE_APK" "$@"

verify_one() {
  local source=$1
  local mode=$2
  local base
  base=$(basename "${source%.*}")
  shopt -s nullglob
  local outputs=( "$OUTPUT_DIR/${base}-"*-lspatched.apk )
  [[ ${#outputs[@]} -eq 1 ]] || {
    echo "Expected exactly one patched output for $source; found ${#outputs[@]}." >&2
    exit 1
  }
  AAPT="$AAPT" bash "$(dirname "$0")/verify-patched-apk.sh" \
    "$source" "${outputs[0]}" "$MOCHI_APK" "$mode"
}

verify_one "$BASE_APK" base
for split in "$@"; do
  verify_one "$split" split
done

echo "Verified: patched Instagram APK set contains only MOCHI, adds no Android permissions, and keeps signature bypass disabled."
