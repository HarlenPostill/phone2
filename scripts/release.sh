#!/usr/bin/env bash
# Cut a phone2 release that installed launchers pick up on their own (launcher/.../Updater.kt).
#
#   scripts/release.sh 0.2 ["Release notes"]
#
# Sets versionName (versionCode follows it), commits, builds the minified release APK signed with
# your key (keystore.properties or PHONE2_KEYSTORE*; see launcher/build.gradle.kts), tags
# v<version> on main, pushes and publishes a GitHub release with phone2-v<version>.apk. Android only
# accepts an update signed with the same key as the installed build, so always sign with that key.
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

./gradlew -q :launcher:assembleRelease
built="launcher/build/outputs/apk/release/launcher-release.apk"
if [[ ! -f "$built" ]]; then
  git checkout -q launcher/build.gradle.kts
  echo "No signed release APK: set up keystore.properties (see keystore.properties.example)" >&2
  exit 1
fi
apk="launcher/build/outputs/apk/release/phone2-v$version.apk"
cp "$built" "$apk"

git commit -qam "Release v$version"
git tag "v$version"
git push -q origin main "v$version"
if [[ -n "$notes" ]]; then
  gh release create "v$version" "$apk" --title "phone2 v$version" --notes "$notes"
else
  gh release create "v$version" "$apk" --title "phone2 v$version" --generate-notes
fi
