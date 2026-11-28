#!/usr/bin/env bash
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"

SOURCE_DIRS=(
  "app/src/main"
  "engine/src/main"
  "instagram-adapter/src/main"
)

# These APIs are outside MOCHI's visual-settings and navigation-rendering scope.
# The scanner is intentionally strict: a match requires an explicit security review
# before a future change can be accepted.
SOURCE_PATTERN='(okhttp3|retrofit2|ktor\.client|com\.android\.volley|java\.net\.(URL|Socket|DatagramSocket|HttpURLConnection|URLConnection)|android\.telephony|SmsManager|Telephony|ContactsContract|CameraManager|MediaRecorder|MediaProjection|AccessibilityService|InputMethodService|ClipboardManager|UsageStatsManager|MediaStore|PackageInstaller|AccountManager|VpnService|LocationManager|BluetoothAdapter|WifiManager|sendBroadcast|startActivity|startService|bindService|performClick|dispatchTouchEvent|GestureDescription|Runtime\.getRuntime\(\)\.exec|ProcessBuilder)'

if grep -R -n -E \
  --include='*.kt' --include='*.java' \
  "$SOURCE_PATTERN" "${SOURCE_DIRS[@]}"; then
  echo "SECURITY SCAN FAILED: a network, sensitive-data, automation or device-control API was found."
  exit 1
fi

BUILD_PATTERN='(okhttp|retrofit|ktor-client|volley|firebase-(analytics|crashlytics)|sentry|amplitude|mixpanel|appsflyer|onesignal|adjust-sdk)'
if grep -n -E "$BUILD_PATTERN" \
  app/build.gradle.kts engine/build.gradle.kts instagram-adapter/build.gradle.kts; then
  echo "SECURITY SCAN FAILED: an unapproved network, analytics or tracking dependency was found."
  exit 1
fi

echo "SECURITY SOURCE SCAN PASSED: no banned network, sensitive-data, automation or tracking APIs found in MOCHI production source."
