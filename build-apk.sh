#!/usr/bin/env bash
# build-apk.sh — Build a debug APK for Virtuoso on Linux
#
# Prerequisites (must be installed and on PATH before running):
#   • Node.js 20.19+ (https://nodejs.org) — `cap sync` fetches Node 24 via npx (Capacitor CLI 9 needs it)
#   • Java JDK 21 or newer, 25 recommended as in CI (https://adoptium.net) — JAVA_HOME, or javac on PATH
#   • Android SDK with:
#       - Android platform (API 36)
#       - build-tools (36.x)
#       - platform-tools (adb)
#   • ANDROID_HOME or ANDROID_SDK_ROOT env var pointing to the SDK root
#
# Usage:
#   chmod +x build-apk.sh
#   ./build-apk.sh
#
# The finished APK is copied to ./virtuoso-debug.apk

set -euo pipefail

# ── Colours ──────────────────────────────────────────────────────────────────
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; CYAN='\033[0;36m'; NC='\033[0m'
ok()   { echo -e "${GREEN}✓${NC} $*"; }
info() { echo -e "${CYAN}▸${NC} $*"; }
warn() { echo -e "${YELLOW}⚠${NC} $*"; }
die()  { echo -e "${RED}✗ ERROR:${NC} $*" >&2; exit 1; }

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# ── 1. Prerequisite checks ────────────────────────────────────────────────────
info "Checking prerequisites…"

command -v node  >/dev/null 2>&1 || die "Node.js not found. Install from https://nodejs.org"
command -v npm   >/dev/null 2>&1 || die "npm not found. Install Node.js from https://nodejs.org"

NODE_VER=$(node -e "process.stdout.write(process.version.replace('v',''))")
NODE_MAJOR=$(echo "$NODE_VER" | cut -d. -f1)
[[ "$NODE_MAJOR" -ge 20 ]] || die "Node.js 20.19+ required (found v$NODE_VER)"

# Capacitor 9 compiles for Java 21. Ask javac, not java: a JRE alone cannot build.
JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
JAVA_VER=$("$JAVAC" -version 2>&1 | sed -nE 's/^javac ([0-9]+).*/\1/p') || true
[[ "${JAVA_VER:-0}" -ge 21 ]] || die "JDK 21+ not found (javac: ${JAVA_VER:-none}). Install it (sudo apt install openjdk-25-jdk) or set JAVA_HOME."
export JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v "$JAVAC")")")")"

# Resolve Android SDK
ANDROID_SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$ANDROID_SDK" ]]; then
  # Common default locations on Linux
  for candidate in "$HOME/Android/Sdk" "$HOME/.android/sdk" "/opt/android-sdk"; do
    [[ -d "$candidate" ]] && ANDROID_SDK="$candidate" && break
  done
fi
[[ -n "$ANDROID_SDK" && -d "$ANDROID_SDK" ]] \
  || die "Android SDK not found. Set ANDROID_HOME to your SDK root.\nCommon path: ~/Android/Sdk"

export ANDROID_HOME="$ANDROID_SDK"
export ANDROID_SDK_ROOT="$ANDROID_SDK"

# Ensure the SDK local.properties exists for Gradle
LOCAL_PROPS="android/local.properties"
if [[ ! -f "$LOCAL_PROPS" ]] || ! grep -q "sdk.dir" "$LOCAL_PROPS"; then
  echo "sdk.dir=$ANDROID_SDK" > "$LOCAL_PROPS"
  ok "Wrote $LOCAL_PROPS"
fi

ok "Prerequisites satisfied (Node v$NODE_VER, Java $JAVA_VER, SDK at $ANDROID_SDK)"

# ── 2. Install npm dependencies ───────────────────────────────────────────────
info "Installing npm dependencies…"
npm ci --prefer-offline 2>/dev/null || npm install
ok "npm dependencies installed"

# ── 3. Generate icons (PWA & Native Android) ──────────────────────────────────
if [[ -f "public/icons/icon_app.png" ]]; then
  info "Preparing assets for native icon generation…"
  mkdir -p assets
  cp "public/icons/icon_app.png" "assets/icon-only.png"
  cp "public/icons/icon_app.png" "assets/icon.png"

  info "Generating native Android icons…"
  npx capacitor-assets generate --android
  ok "Native Android icons generated"
fi

if [[ ! -f "public/icons/icon-192.png" || ! -f "public/icons/icon-512.png" ]]; then
  info "Generating placeholder PWA icons…"
  node scripts/generate-icons.mjs
  ok "PWA icons generated"
else
  ok "PWA icons already present"
fi

# ── 4. Vite production build ──────────────────────────────────────────────────
info "Building web app with Vite…"
npm run build
ok "Web build complete (dist/)"

# ── 5. Sync web assets into Android project ──────────────────────────────────
info "Syncing web assets into Android project (using Node 24 via npx)…"
npx -p node@24 cap sync android
ok "Capacitor sync complete"

# ── 6. Build debug APK with Gradle ───────────────────────────────────────────
info "Building debug APK…"
cd android

# Make Gradle wrapper executable
chmod +x gradlew

# One run; pipefail (set above) makes a Gradle failure stop the script.
./gradlew assembleDebug --no-daemon --warning-mode all
cd ..

APK_SRC="android/app/build/outputs/apk/debug/app-debug.apk"
APK_DST="virtuoso-debug.apk"

[[ -f "$APK_SRC" ]] || die "APK not found at $APK_SRC — check Gradle output above"
cp "$APK_SRC" "$APK_DST"

SIZE=$(du -h "$APK_DST" | cut -f1)
ok "Debug APK ready: $APK_DST ($SIZE)"
echo ""
echo -e "${GREEN}All done!${NC}"
echo "  Install on a connected device:  adb install -r $APK_DST"
echo "  Or transfer to the device manually and open it."
