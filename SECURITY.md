# Security Policy

## Supported versions

Only the latest release receives security fixes. Please update to the newest
version from the [Releases](https://github.com/uppnrise/antiidle/releases) page
before reporting an issue.

## Reporting a vulnerability

Please **do not** open a public issue for security problems.

Use GitHub's private vulnerability reporting instead: open the
[Security tab](https://github.com/uppnrise/antiidle/security/advisories/new) of this
repository and choose **Report a vulnerability**. Include the affected version, steps
to reproduce and the impact you observed.

You can expect an initial response within a few days. Confirmed issues are fixed in a
new release and documented in the [CHANGELOG](CHANGELOG.md).

## Scope notes

AntiIdle runs locally, makes no network connections and collects no data. Its
configuration and logs are stored under `~/.antiidle/`. Dependencies are monitored with
Renovate and scanned for known vulnerabilities before each release.
