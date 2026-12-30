#!/usr/bin/env bash
# Build the macOS downloads from the Apple Silicon and Intel release builds
# (run on a Mac, after `cargo build --release --target aarch64-apple-darwin`
# and `--target x86_64-apple-darwin` for zr-app and zr-cli):
#
#   dist/zr-launcher-macos.zip   ZR Launcher.app (what people download)
#   dist/zr-launcher-macos       the launcher program alone (what updates replace)
#   dist/zr-macos                the command line tool
#
# Everything is universal (both kinds of Mac). With APPLE_SIGN_IDENTITY set (the release workflow sets it
# from its Apple secrets) it is signed with that Developer ID and the app is notarized by Apple and stapled
# (APPLE_API_KEY_PATH, APPLE_API_KEY_ID and APPLE_API_ISSUER too); without them it is ad-hoc signed and macOS
# asks once before opening it.
#
# Usage: packaging/macos/make-app.sh <version>
set -euo pipefail

VERSION="${1:?version, like 0.2.0}"
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../.." && pwd)"
OUT="$ROOT/dist"
APP="$OUT/ZR Launcher.app"
ARM="$ROOT/target/aarch64-apple-darwin/release"
INTEL="$ROOT/target/x86_64-apple-darwin/release"

# Sign with the Developer ID (hardened runtime, as notarization needs) or ad hoc.
sign() {
  if [ -n "${APPLE_SIGN_IDENTITY:-}" ]; then
    codesign --force --options runtime --timestamp --sign "$APPLE_SIGN_IDENTITY" "$@"
  else
    codesign --force --sign - "$@"
  fi
}

mkdir -p "$OUT"
rm -rf "$APP"
lipo -create "$ARM/zr-launcher" "$INTEL/zr-launcher" -output "$OUT/zr-launcher-macos"
lipo -create "$ARM/zr" "$INTEL/zr" -output "$OUT/zr-macos"
sign "$OUT/zr-launcher-macos"
sign "$OUT/zr-macos"

mkdir -p "$APP/Contents/MacOS" "$APP/Contents/Resources"
cp "$OUT/zr-launcher-macos" "$APP/Contents/MacOS/zr-launcher"
sed "s/@VERSION@/$VERSION/g" "$HERE/Info.plist" > "$APP/Contents/Info.plist"
cp "$ROOT/THIRD_PARTY_NOTICES" "$APP/Contents/Resources/THIRD_PARTY_NOTICES"

# The icon, drawn by the launcher itself at every size macOS wants.
ICONSET="$(mktemp -d)/AppIcon.iconset"
mkdir -p "$ICONSET"
for size in 16 32 128 256 512; do
  "$OUT/zr-launcher-macos" --write-icon "$ICONSET/icon_${size}x${size}.png" "$size"
  "$OUT/zr-launcher-macos" --write-icon "$ICONSET/icon_${size}x${size}@2x.png" "$((size * 2))"
done
iconutil -c icns "$ICONSET" -o "$APP/Contents/Resources/AppIcon.icns"

sign --deep "$APP"
(cd "$OUT" && rm -f zr-launcher-macos.zip && ditto -c -k --keepParent "ZR Launcher.app" zr-launcher-macos.zip)

# Notarization: Apple scans the app; the ticket is stapled to it so it opens without any warning, offline too.
if [ -n "${APPLE_SIGN_IDENTITY:-}" ] && [ -n "${APPLE_API_KEY_PATH:-}" ]; then
  echo "Notarizing (Apple's scan can take a few minutes)"
  result="$OUT/notarization.json"
  xcrun notarytool submit "$OUT/zr-launcher-macos.zip" --key "$APPLE_API_KEY_PATH" \
    --key-id "$APPLE_API_KEY_ID" --issuer "$APPLE_API_ISSUER" --wait --output-format json > "$result" || true
  cat "$result"
  if ! grep -q '"status" *: *"Accepted"' "$result"; then
    id=$(sed -n 's/.*"id" *: *"\([^"]*\)".*/\1/p' "$result" | head -1)
    [ -n "$id" ] && xcrun notarytool log "$id" --key "$APPLE_API_KEY_PATH" --key-id "$APPLE_API_KEY_ID" --issuer "$APPLE_API_ISSUER" || true
    echo "Notarization was not accepted" >&2
    exit 1
  fi
  xcrun stapler staple "$APP"
  (cd "$OUT" && rm -f zr-launcher-macos.zip && ditto -c -k --keepParent "ZR Launcher.app" zr-launcher-macos.zip)
fi
echo "Built $OUT/zr-launcher-macos.zip"
