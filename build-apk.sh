#!/usr/bin/env bash
# Builds the debug app and leaves it in ./virtuoso-debug.apk. It installs beside the released app.
# Needs JDK 21 or later and the Android SDK (local.properties, ANDROID_HOME or ~/Android/Sdk).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"
[[ -f local.properties || -n "${ANDROID_HOME:-}" ]] || export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk virtuoso-debug.apk
echo "Ready: $PWD/virtuoso-debug.apk (adb install -r virtuoso-debug.apk)"
