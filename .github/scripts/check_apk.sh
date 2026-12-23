#!/usr/bin/env bash
# Checks that an APK asks for no unexpected permissions and is signed with the shared debug key.
# Usage: check_apk.sh <apk>   (needs ANDROID_HOME)
set -euo pipefail

apk="$1"
tools="$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort -V | tail -1)"

# Add a permission here only if the change that needs it says why.
expected="android.permission.ACCESS_NETWORK_STATE
android.permission.INTERNET
com.psnp.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
actual="$("${tools}aapt2" dump permissions "$apk" | sed -n "s/^uses-permission: name='\([^']*\)'.*/\1/p" | sort)"
if [ "$actual" != "$expected" ]; then
  echo "::error::The permissions of the APK changed (< expected, > actual):"
  diff <(echo "$expected") <(echo "$actual") || true
  exit 1
fi

# The certificate in androidApp/debug.keystore. With another one, Android refuses to update an installed app.
certificate="db5850aa86e19d73c51cab61b5f1a7ec1772a77ec77b3b604aed22a17f7b4693"
if ! "${tools}apksigner" verify --print-certs "$apk" | grep -q "SHA-256 digest: $certificate"; then
  echo "::error::The APK is not signed with androidApp/debug.keystore."
  exit 1
fi
echo "Permissions and signature are as expected."
