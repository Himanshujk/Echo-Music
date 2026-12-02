#!/usr/bin/env bash
# Bump the version, push it, then build, sign and publish the GitHub release.
#
#   scripts/release.sh [patch|minor|major] [--yes] [--dry-run]     (default: patch)
#
# Normally run as `make release` (BUMP=minor, YES=1). Needs a clean main that matches origin/main.
# Installed apps then offer the new release in Settings > Updates and at startup.
set -euo pipefail
cd "$(dirname "$0")/.."

fail() { echo "release: $*" >&2; exit 1; }

bump=patch yes="" dry=""
for arg in "$@"; do
  case "$arg" in
    patch|minor|major) bump="$arg" ;;
    --yes) yes=1 ;;
    --dry-run) dry=1 ;;
    *) fail "unknown argument: $arg" ;;
  esac
done

gradle=app/build.gradle.kts
old="$(sed -n 's/^ *versionName = "\(.*\)"$/\1/p' "$gradle" | head -1)"
code="$(sed -n 's/^ *versionCode = \([0-9]*\)$/\1/p' "$gradle" | head -1)"
[[ "$old" =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)$ ]] || fail "versionName '$old' in $gradle is not x.y.z"
[ -n "$code" ] || fail "could not read versionCode from $gradle"
major="${BASH_REMATCH[1]}" minor="${BASH_REMATCH[2]}" patch="${BASH_REMATCH[3]}"
case "$bump" in
  major) new="$((major + 1)).0.0" ;;
  minor) new="$major.$((minor + 1)).0" ;;
  patch) new="$major.$minor.$((patch + 1))" ;;
esac
newcode=$((code + 1)) # versionCode only has to grow
tag="v$new"

echo "Release $old ($code) -> $new ($newcode), tag $tag"
[ -z "$dry" ] || exit 0

# Name the repo outright: gh has no default repository in some shells and then fails (or, in a
# check like `gh release view`, looks like "no such release").
repo="$(git remote get-url origin | sed -E 's#^(git@github.com:|https://github.com/)##; s#\.git$##')"
branch="$(gh repo view "$repo" --json defaultBranchRef -q .defaultBranchRef.name)"
[ "$(git rev-parse --abbrev-ref HEAD)" = "$branch" ] || fail "switch to $branch first"
git diff --quiet && git diff --cached --quiet || fail "commit or stash your changes first"
git fetch -q origin "$branch"
[ "$(git rev-parse HEAD)" = "$(git rev-parse "origin/$branch")" ] || fail "$branch is not in sync with origin/$branch; pull or push first"
if gh release view "$tag" --repo "$repo" >/dev/null 2>&1; then fail "$tag already exists; nothing to do"; fi

if [ -z "$yes" ]; then
  read -r -p "Bump, push $branch, build (~5 min) and publish $tag publicly? [y/N] " answer
  [ "$answer" = y ] || [ "$answer" = Y ] || fail "cancelled"
fi

sed -i '' -e "s/^\( *versionName = \)\".*\"$/\1\"$new\"/" -e "s/^\( *versionCode = \)[0-9]*$/\1$newcode/" "$gradle"
[ "$(git diff --numstat "$gradle" | cut -f1)" = 2 ] || { git checkout -q "$gradle"; fail "unexpected changes to $gradle"; }

git add "$gradle"
git commit -q -m "chore(release): $new"
git push -q origin "$branch"
echo "Pushed chore(release): $new"

scripts/publish-release.sh --yes
