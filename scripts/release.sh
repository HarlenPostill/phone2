#!/usr/bin/env bash
# Cut a phone2 release that installed launchers pick up on their own (launcher/.../Updater.kt).
#
#   scripts/release.sh 0.2 ["Release notes"]
#
# Sets versionName (versionCode follows it), commits, builds the APK, tags v<version> on main, pushes
# and publishes a GitHub release with phone2-v<version>.apk. Run it on the machine whose debug key
# signed the installed build: Android only accepts an update signed with the same key.
set -euo pipefail
cd "$(dirname "$0")/.."

version="${1:?usage: scripts/release.sh <version> [notes]}"
notes="${2:-}"
[[ "$version" =~ ^[0-9]+(\.[0-9]+){0,2}$ ]] || { echo "Version must look like 1, 1.2 or 1.2.3" >&2; exit 1; }
[[ "$(git branch --show-current)" == main ]] || { echo "Release from main" >&2; exit 1; }
[[ -z "$(git status --porcelain)" ]] || { echo "Commit or stash your changes first" >&2; exit 1; }
git fetch -q origin main
[[ "$(git rev-parse HEAD)" == "$(git rev-parse origin/main)" ]] || { echo "main isn't in step with origin/main" >&2; exit 1; }
! git rev-parse -q --verify "refs/tags/v$version" >/dev/null || { echo "v$version already exists" >&2; exit 1; }

sed -i '' -E "s/^( *versionName = )\"[^\"]*\"/\1\"$version\"/" launcher/build.gradle.kts
grep -q "versionName = \"$version\"" launcher/build.gradle.kts || { echo "Couldn't set versionName" >&2; exit 1; }

./gradlew -q :launcher:assembleDebug
apk="launcher/build/outputs/apk/debug/phone2-v$version.apk"
cp launcher/build/outputs/apk/debug/launcher-debug.apk "$apk"

git commit -qam "Release v$version"
git tag "v$version"
git push -q origin main "v$version"
if [[ -n "$notes" ]]; then
  gh release create "v$version" "$apk" --title "phone2 v$version" --notes "$notes"
else
  gh release create "v$version" "$apk" --title "phone2 v$version" --generate-notes
fi
