#!/usr/bin/env bash
# Release helper for AntiIdle.
#
#   tools/release.sh prepare <version> [--skip-build]   bump version, changelog, notes skeleton, build + test
#   tools/release.sh publish <version>                  create the GitHub release and verify its assets
#
# Set DRY_RUN=1 to print the commands that change something outside the working tree.
# See docs/RELEASING.md for the full process.
set -euo pipefail

REPO="uppnrise/antiidle"
EXPECTED_ASSETS=(
  "antiidle-%s.jar" "antiidle-%s-all.jar" "antiidle-%s-sources.jar" "antiidle-%s-javadoc.jar"
  "antiidle-%s.zip" "antiidle-%s.tar" "AntiIdle-%s.exe" "AntiIdle-%s.dmg" "antiidle_%s_amd64.deb"
)

die() { echo "error: $*" >&2; exit 1; }
run() { if [ "${DRY_RUN:-0}" = 1 ]; then echo "[dry-run] $*"; else "$@"; fi; }

cd "$(git rev-parse --show-toplevel)"

[ $# -ge 2 ] || die "usage: tools/release.sh prepare|publish <version> [--skip-build]"
cmd=$1; version=$2; shift 2
[[ $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || die "version must look like 1.2.3 (got '$version')"
notes="docs/release-notes/v$version.md"

current_version() { sed -n "s/^version = '\(.*\)'/\1/p" build.gradle; }

prepare() {
  local skip_build=0
  [ "${1:-}" = "--skip-build" ] && skip_build=1
  [ -z "$(git status --porcelain)" ] || die "working tree is not clean"
  [ "$(git branch --show-current)" != "master" ] || die "run prepare on a release branch, not master"
  local current; current=$(current_version)
  [ -n "$current" ] || die "could not read the current version from build.gradle"
  [ "$current" != "$version" ] || die "build.gradle is already at $version"
  grep -q "^## \[Unreleased\]" CHANGELOG.md || die "CHANGELOG.md has no [Unreleased] section"
  ! grep -q "^## \[$version\]" CHANGELOG.md || die "CHANGELOG.md already has a section for $version"

  # Version: build.gradle is the single source (translations are filled in at build time)
  perl -pi -e "s/^version = '\Q$current\E'/version = '$version'/" build.gradle
  # README badge and jar file names
  perl -pi -e "s/Version-\Q$current\E-blue/Version-$version-blue/; s/antiidle-\Q$current\E/antiidle-$version/g" README.md
  # CHANGELOG: turn the Unreleased entries into the new version
  perl -0pi -e "s/## \[Unreleased\]\n/## [Unreleased]\n\n## [$version] - $(date +%F)\n/" CHANGELOG.md

  if [ ! -f "$notes" ]; then
    mkdir -p docs/release-notes
    {
      echo "# AntiIdle v$version"
      echo
      echo "Released $(date +%F)."
      echo
      echo "## Changes"
      echo
      # copy the new CHANGELOG section as a starting point
      awk -v v="## [$version]" 'index($0,v)==1{f=1;next} /^## \[/{f=0} f' CHANGELOG.md | sed '/./,$!d'
      echo
      echo "## Code signing"
      echo
      echo "The installers are **not code signed**. Windows SmartScreen may warn on first launch (More info → Run anyway) and macOS asks for a manual confirmation (right-click → Open)."
      echo
      echo "## Downloads"
      echo
      echo "Native installers (bundled Java runtime): \`.exe\` (Windows), \`.dmg\` (macOS, Apple Silicon), \`.deb\` (Debian/Ubuntu). Or use the all-dependencies JAR (\`antiidle-$version-all.jar\`, Java 21 required) or the \`.zip\`/\`.tar\` distribution."
    } > "$notes"
  fi

  if [ "$skip_build" = 0 ]; then
    ./gradlew clean build spotbugsMain checkstyleMain jacocoTestReport jacocoTestCoverageVerification
  fi

  cat <<MSG

Prepared $current -> $version. Still to do by hand:
  1. Edit the README section "What's New in v$version" and review $notes
  2. git add -A && git commit, push the branch, open a PR and wait for CI
  3. Merge the PR, then: git checkout master && git pull && tools/release.sh publish $version
MSG
}

publish() {
  [ "$(git branch --show-current)" = "master" ] || die "publish must run on master"
  [ -z "$(git status --porcelain)" ] || die "working tree is not clean"
  git fetch -q origin master
  [ "$(git rev-parse HEAD)" = "$(git rev-parse origin/master)" ] || die "master is not up to date with origin/master"
  [ "$(current_version)" = "$version" ] || die "build.gradle says $(current_version), not $version"
  [ -f "$notes" ] || die "missing release notes: $notes"
  ! git ls-remote --exit-code --tags origin "v$version" >/dev/null 2>&1 || die "tag v$version already exists"

  run gh release create "v$version" --repo "$REPO" --target master \
    --title "AntiIdle v$version" --notes-file "$notes"
  [ "${DRY_RUN:-0}" = 1 ] && return 0

  echo "Waiting for the release workflows to attach the assets (up to 30 minutes)..."
  local missing
  for _ in $(seq 1 90); do
    missing=()
    local names; names=$(gh release view "v$version" --repo "$REPO" --json assets --jq '.assets[].name')
    for pattern in "${EXPECTED_ASSETS[@]}"; do
      # shellcheck disable=SC2059
      local name; name=$(printf "$pattern" "$version")
      grep -qxF "$name" <<<"$names" || missing+=("$name")
    done
    [ ${#missing[@]} -eq 0 ] && { echo "All ${#EXPECTED_ASSETS[@]} assets are attached."; return 0; }
    sleep 20
  done
  die "assets still missing after 30 minutes: ${missing[*]}. Check the workflow runs: gh run list --repo $REPO"
}

case $cmd in
  prepare) prepare "$@" ;;
  publish) publish ;;
  *) die "unknown command '$cmd'" ;;
esac
