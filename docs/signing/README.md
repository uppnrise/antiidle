# Windows code signing (SignPath Foundation)

The `Native Installers` workflow signs the Windows installer of every **published release** with
[SignPath](https://about.signpath.io) once the repository is configured. Until then the signing steps
are skipped and the installer stays unsigned (see the Code Signing Policy in the main README).

## One-time setup after the SignPath Foundation approves the project

1. In SignPath, add the predefined **GitHub.com** trusted build system to the organization and link it to
   the project.
2. In the project, create an artifact configuration from [`artifact-configuration.xml`](artifact-configuration.xml)
   and make it the default one. Set the product name and version metadata requirements as the program asks.
3. Create an API token for a user that is allowed to submit signing requests for the release signing policy.
4. In this repository (Settings → Secrets and variables → Actions) add:

   | Kind | Name | Value |
   |---|---|---|
   | Secret | `SIGNPATH_API_TOKEN` | the API token from step 3 |
   | Variable | `SIGNPATH_ORGANIZATION_ID` | the SignPath organization ID |
   | Variable | `SIGNPATH_PROJECT_SLUG` | the SignPath project slug |
   | Variable | `SIGNPATH_SIGNING_POLICY_SLUG` | the release signing policy slug |

5. Publish a release. The workflow uploads the unsigned installer, submits a signing request and waits for the
   manual approval in SignPath (up to one hour), replaces the installer with the signed file and verifies the
   signature (`Get-AuthenticodeSignature`) before attaching it to the release.
6. Update the README (Code Signing Policy "Status" note) and the release notes: the release is now signed.

## Notes and limitations

- Only runs for `release` events; manual `workflow_dispatch` runs never request a signature.
- All jobs leading up to the signing request run on GitHub-hosted runners, as the open-source program requires.
- Only the installer is signed. The `AntiIdle.exe` launcher inside it and the bundled Java runtime files are
  not signed separately.
- The installer produced by `jpackage --type exe` is a WiX bundle. If SignPath rejects it, build an `msi`
  instead (`./gradlew jpackage -PpackageType=msi`) and switch the artifact configuration to an `<msi-file>`.
