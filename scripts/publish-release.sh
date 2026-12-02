#!/usr/bin/env bash
# Publish the signed release APK as a GitHub release: what the in-app updater polls for.
#
#   scripts/publish-release.sh           show what would be published, then ask
#   scripts/publish-release.sh --yes     no questions
#
# Before running: bump versionName and versionCode in app/build.gradle.kts, commit, and push
# the default branch. The release is tagged v<versionName> at the pushed commit, so the source
# of the release is exactly what you pushed. Installed apps then see the new tag, offer it in
# Settings > Updates (and at startup), and install it over themselves. That only works when
# the APK is signed with the same key as the installed app: see scripts/release-local.sh.
set -euo pipefail
cd "$(dirname "$0")/.."

fail() { echo "publish-release: $*" >&2; exit 1; }

# apksigner is a shell script that needs Java; release-local.sh sets this only for its own process.
if [ -z "${JAVA_HOME:-}" ] && command -v brew >/dev/null; then
  JAVA_HOME="$(brew --prefix openjdk@21)/libexec/openjdk.jdk/Contents/Home"
fi
export JAVA_HOME

version="$(sed -n 's/^ *versionName = "\(.*\)"$/\1/p' app/build.gradle.kts | head -1)"
tag="v$version"
repo="$(git remote get-url origin | sed -E 's#^(git@github.com:|https://github.com/)##; s#\.git$##')" # explicit: gh may have no default repo
app_repo="$(sed -n 's/.*findProperty("updateRepo").*: "\(.*\)"$/\1/p' app/build.gradle.kts | head -1)"
branch="$(gh repo view "$repo" --json defaultBranchRef -q .defaultBranchRef.name)"

[ -n "$version" ] || fail "could not read versionName from app/build.gradle.kts"
[ "$repo" = "$app_repo" ] || fail "the app polls $app_repo for updates but this repo is $repo; fix UPDATE_REPO in app/build.gradle.kts"
git diff --quiet && git diff --cached --quiet || fail "commit or stash your changes first"
git fetch -q origin "$branch"
[ "$(git rev-parse HEAD)" = "$(git rev-parse "origin/$branch")" ] \
  || fail "HEAD is not origin/$branch; push (and be on $branch) so the release matches its source"
if gh release view "$tag" --repo "$repo" >/dev/null 2>&1; then
  fail "$tag already exists in $repo; bump versionName first"
fi

scripts/release-local.sh

apk="app/build/outputs/apk/universalFoss/release/app-universal-foss-release.apk"
sha="$(shasum -a 256 "$apk" | cut -d' ' -f1)"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
apksigner="$(ls "$sdk"/build-tools/*/apksigner | tail -1)"
cert="$("$apksigner" verify --print-certs "$apk" | sed -n 's/.*certificate SHA-256 digest: //p' | head -1)"
tmp="$(mktemp -d)"
printf '%s  %s\n' "$sha" "$(basename "$apk")" > "$tmp/$(basename "$apk").sha256"
printf '%s  signing-certificate\n' "$cert" > "$tmp/signing-certificate.sha256"

# What the app shows as "What's new": the release body (Settings > Updates) and changelog.json
# (the update dialog and the post-update dialog), both from upcomingupdate.json. The hashes live in
# the .sha256 assets, not in the body, which users read.
notes="Echo Music $version"
if [ -f upcomingupdate.json ]; then
  jq '{description: "", changelog: [
        (if (.features | length) > 0 then {title: "Features", items: .features} else empty end),
        (if (.bug_fixes | length) > 0 then {title: "Bug fixes", items: .bug_fixes} else empty end)]}' \
    upcomingupdate.json > "$tmp/changelog.json"
  notes="$(jq -r '[(if (.features | length) > 0 then "## Features\n" + (.features | map("- " + .) | join("\n")) else empty end),
                   (if (.bug_fixes | length) > 0 then "## Bug fixes\n" + (.bug_fixes | map("- " + .) | join("\n")) else empty end)]
                  | join("\n\n")' upcomingupdate.json)"
fi
assets=("$apk" "$tmp/$(basename "$apk").sha256" "$tmp/signing-certificate.sha256")
[ ! -f "$tmp/changelog.json" ] || assets+=("$tmp/changelog.json")

echo
echo "Publish $tag to $repo at $(git rev-parse --short HEAD):"
echo "  $apk ($(du -h "$apk" | cut -f1))"
echo "  sha256 $sha"
if [ "${1:-}" != "--yes" ]; then
  read -r -p "Create this public release? [y/N] " answer
  [ "$answer" = "y" ] || [ "$answer" = "Y" ] || fail "cancelled"
fi

gh release create "$tag" "${assets[@]}" \
  --repo "$repo" --target "$(git rev-parse HEAD)" \
  --title "Echo Music - $tag" --notes "$notes"
rm -rf "$tmp"
