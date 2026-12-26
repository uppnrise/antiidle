# Releasing AntiIdle

Releases are published from `master`. The version number lives **only** in `build.gradle`; the
translations pick it up at build time, and `tools/release.sh` updates the README badge, jar names and
the CHANGELOG.

## 1. Prepare (on a branch)

```bash
git checkout -b release/vX.Y.Z
tools/release.sh prepare X.Y.Z          # add --skip-build to skip the full local build
```

This bumps `build.gradle`, README badge/jar names, turns `[Unreleased]` in `CHANGELOG.md` into
`[X.Y.Z] - <date>`, creates a skeleton `docs/release-notes/vX.Y.Z.md` and runs
`./gradlew clean build spotbugsMain checkstyleMain jacocoTestReport jacocoTestCoverageVerification`.

Then by hand:

- Rewrite the README section "What's New in vX.Y.Z".
- Review the generated release notes (they are used verbatim as the GitHub release description).
- Commit, push, open a pull request and wait for the `CI/CD Pipeline` checks to pass.

## 2. Publish (on master)

After the pull request is merged:

```bash
git checkout master && git pull
tools/release.sh publish X.Y.Z
```

This creates the GitHub release `vX.Y.Z` (tag on `master`) from the release notes. Publishing triggers:

| Workflow | Attaches |
|---|---|
| `CI/CD Pipeline` (release job) | `antiidle-X.Y.Z.jar`, `-all.jar`, `-sources.jar`, `-javadoc.jar`, `.zip`, `.tar` |
| `Native Installers` | `AntiIdle-X.Y.Z.exe`, `AntiIdle-X.Y.Z.dmg`, `antiidle_X.Y.Z_amd64.deb` |

The script waits until all nine assets are attached (up to 30 minutes; macOS runners are sometimes slow
to start).

## 3. Verify

- `gh release view vX.Y.Z --repo uppnrise/antiidle` shows the expected notes and nine assets.
- Compare checksums: `gh api repos/uppnrise/antiidle/releases/tags/vX.Y.Z --jq '.assets[]|"\(.name) \(.digest)"'`
  against `shasum -a 256` of the downloaded files.
- Start the fat JAR once (`java -jar antiidle-X.Y.Z-all.jar`) and check the About dialog shows the version.

## Notes

- Releases are not code signed (see the README for the first-launch warnings). Do not describe them as signed.
- Never delete or move a published tag. If a release is wrong, publish a new patch version.
- `DRY_RUN=1 tools/release.sh publish X.Y.Z` prints the `gh` command without running it.
