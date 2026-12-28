# Local setup troubleshooting

[Developer setup](development.md) · [Current status](implementation/status.md) · [Phase evidence](implementation/reports/P01.md)

Run commands from the repository root. Windows examples use PowerShell and `npm.cmd`; Linux equivalents are in the setup guide. Fix the first failing step and rerun it before continuing. Do not bypass validation with `--force`, `--legacy-peer-deps`, disabled engine checks or disabled TLS verification.

## Issues encountered during P01

This table separates real observations from defects found by inspection. Historical failures and subsequent results remain in the phase report.

| Issue                                               | What happened                                                                                   | Correction and current evidence                                                                                                                                                                                                                                                   |
| --------------------------------------------------- | ----------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| npm registry `EAI_AGAIN`                            | Agent WSL registry DNS failed                                                                   | Windows `npm.cmd ping` returned PONG; user installation and clean `npm ci` then passed                                                                                                                                                                                            |
| Node 22 versus the project pin                      | User's original Node version did not match the required version                                 | User installed Node 26.14.0 and npm 12.2.3; Windows checks passed                                                                                                                                                                                                                 |
| Missing root lockfile                               | `npm ci` could not run before a lockfile existed                                                | Generated `package-lock.json` through npm; clean installation passed                                                                                                                                                                                                              |
| `jsx-a11y/prefer-tag-over-role`                     | Explicit `p role="status"` failed lint                                                          | Replaced with semantic `output`, preserving live announcements; lint and React tests passed                                                                                                                                                                                       |
| TypeScript TS5011                                   | Shared declaration emission required an explicit source directory                               | Added `rootDir: "src"` to the shared package config; shared build passed                                                                                                                                                                                                          |
| `release version 27 not supported`                  | Maven selected a JDK that could not compile release 27                                          | Corrected the user's JDK selection; user reported backend BUILD SUCCESS                                                                                                                                                                                                           |
| Oracle Java setup fails in GitHub Actions           | Both Java jobs could not resolve `27.0.1+1` from the four-part input `27.0.1.1`                 | Resolve Oracle by major `27`, check latest, then enforce the exact installed release from `.java-version`; user subsequently reported all three CI jobs passed after this workflow fix                                                                                            |
| Infrastructure timeout after healthy messages       | Python's initial Compose command exceeded its 180-second process budget                         | Separated pulls/startup, streamed lifecycle output and added bounded budgets; real Windows persistence/privacy smoke passed                                                                                                                                                       |
| Windows executable interop failure in WSL           | Agent got `UtilBindVsockAnyPort` socket errors and could not run Windows-installed native tools | User ran the checks successfully from Windows PowerShell; agent-side interop remains unavailable                                                                                                                                                                                  |
| Missing infrastructure in gate copies               | Review found that the formatter checked `infra/`, but the disposable copy omitted it            | Added `infra/`; scope inspection passed, real Windows gate verification subsequently passed; user subsequently reported GitHub Linux CI passed                                                                                                                                    |
| Gate runner rejected compiler exit code 2           | Review found that only exit code 1 counted as an expected fault                                 | Accept normal nonzero failure exits; controlled runner cases passed, real Windows gate verification subsequently passed; user subsequently reported GitHub Linux CI passed                                                                                                        |
| Nested Maven downloads were not ignored             | Review found that the root-relative ignore rule missed the backend cache                        | Corrected nested patterns; Git-ignore checks passed                                                                                                                                                                                                                               |
| Partial Windows wrapper download could be cached    | Review found that a failed download could leave a final JAR file                                | Use temporary download, nonempty check, success-only rename and cleanup; the user subsequently confirmed `npm.cmd run verify:wrapper` passed failed-download cleanup, leftover partial-file cleanup and successful retry                                                          |
| Silent Windows wrapper fresh-download retry failure | The recovery probe failed on retry with empty output                                            | Cleanup tried to remove the temporary file after renaming it, potentially setting a failed PowerShell exit status. Guarded cleanup, explicitly exit successfully after successful work and report child exit/signal details. User subsequently confirmed the Windows rerun passed |

## npm cannot reach the registry

Observed symptom: `getaddrinfo EAI_AGAIN registry.npmjs.org`. This is a name-resolution/connectivity failure; it is not evidence of a dependency conflict.

```powershell
npm.cmd ping --registry=https://registry.npmjs.org/
Resolve-DnsName registry.npmjs.org
npm.cmd config get registry
```

The public registry URL is `https://registry.npmjs.org/`. If your organization intentionally uses a mirror/proxy, confirm its required configuration instead of overwriting it. Check internet access and whether VPN/proxy rules affect the registry. If Windows works but WSL fails, use the Windows workflow while diagnosing WSL networking separately.

After PONG, rerun `npm.cmd ci`. Do not delete the lockfile or disable TLS to work around DNS errors.

## Wrong Node/npm version or PowerShell script restriction

Observed: the initial Node version was 22. The repository's strict engine policy requires the pinned runtime/package-manager versions.

```powershell
node --version
npm.cmd --version
Get-Content .node-version
Get-Command node -All
```

Install/select the Node version in `.node-version`, reopen PowerShell and verify that PATH selects it. Then install the npm version in `package.json` if necessary. The current pins are Node 26.14.0 and npm 12.2.3.

Potential symptom: PowerShell refuses to execute `npm.ps1`. Use `npm.cmd`, as in the setup guide; changing the machine's execution policy is not needed for these commands.

## npm ci reports a missing or inconsistent lockfile

Observed initially: `npm ci` reported EUSAGE because `package-lock.json` was absent. It is now present in the repository working tree and must be committed.

For a fresh clone, confirm it was included in GitHub. Restore a missing tracked lockfile from the repository instead of generating a different dependency tree unnecessarily. If you intentionally changed dependency declarations, run `npm.cmd install`, review and commit the manifest/lockfile changes together, then verify `npm.cmd ci` and `npm.cmd run check`.

Potential symptom: native-package errors after switching Windows/WSL. Use separate checkouts with dependencies installed in their own operating system. Do not copy or commit `node_modules`.

## Maven reports release version 27 not supported

This means Maven's compiler cannot target the configured Java release. `java` on PATH and Maven's JDK can differ because the wrapper honors `JAVA_HOME`.

```powershell
java -version
javac -version
$env:JAVA_HOME
where.exe java
where.exe javac
.\services\identity-service\mvnw.cmd --version
```

Install/select the JDK pinned in `.java-version`, currently 27.0.1.1. Set `JAVA_HOME` to its actual installation directory. The following path is an example; replace it with your installed JDK directory:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-27"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\services\identity-service\mvnw.cmd --version
.\services\identity-service\mvnw.cmd --batch-mode verify
```

Confirm Maven reports Java 27 before rebuilding. These assignments apply only to this terminal. To persist them, update your Windows user environment variables and reopen terminals. Keep `JAVA_HOME` and PATH consistent. Do not lower the project's release target merely to accommodate an older local JDK.

## Oracle Java setup fails in GitHub Actions

Observed: `web` passed, while `backend` and `integration` failed inside `actions/setup-java@v6.3.0` with `No matching version found for SemVer '27.0.1+1'`, distribution Oracle. Neither job reached the Maven build. The preceding Maven cache-miss messages are informational for a first run; they are not the reported failure.

The four-part patch `27.0.1.1` was being normalized into a SemVer build form that Oracle's lookup could not resolve. Both jobs now use Oracle's documented major-version selector (`java-version: '27'`, `check-latest: true`), then immediately compare the installed `java.version` property with the exact pin in `.java-version`. The source pin and Maven release target remain unchanged. A drifted, missing or older runtime must fail this check. References: [setup-java Oracle configuration](https://github.com/actions/setup-java/blob/v6.3.0/docs/advanced-usage.md#oracle) and [Oracle current downloads](https://www.oracle.com/java/technologies/downloads/).

Commit and push the workflow fix to the pull-request branch, then inspect the new run. Rerunning the old failed run uses its original workflow revision. If the exact-release check fails because a newer patch is now served, review that upstream release and intentionally update the pin/toolchain together; do not delete the verification step to get a green build. A successful setup step only establishes Java availability; Maven and integration checks must still finish.

## Formatting, accessibility lint or shared declaration errors

Observed accessibility error: `Prefer output over role attribute status`. The connectivity UI now uses semantic `output`; keep the announcement and tests aligned. Do not disable the rule or restore the old explicit status role.

Observed compiler error: TS5011 while emitting the shared package. `packages/shared/tsconfig.json` now sets `compilerOptions.rootDir` to `src`. Keep that setting local to the shared package; putting it in the base config can incorrectly constrain web imports of shared source.

For unrelated formatting violations:

```powershell
npm.cmd run format
.\services\identity-service\mvnw.cmd spotless:apply
npm.cmd run check
.\services\identity-service\mvnw.cmd --batch-mode verify
```

Only apply the formatter for the failing project and review its changes. A genuine lint/type error still requires a code fix; formatting alone does not resolve it.

## Docker daemon or WSL integration is unavailable

Potential Windows symptom: the Docker client exists but cannot connect to the daemon. Start Docker Desktop, wait until its engine is running, and select Linux containers. Check:

```powershell
docker version
docker compose version
docker compose ps
```

`docker version` must include server details. If using WSL, enable Docker Desktop integration for that distro and use a Linux toolchain installed inside it. A Windows JDK on disk is not a Linux Java installation.

Observed agent-only symptoms included “docker could not be found in this WSL 2 distro,” `UtilBindVsockAnyPort: socket failed` and `spawnSync /bin/sh EPERM`. These can be execution-environment restrictions; they do not establish a defect in the application. The user's Windows Docker and application checks worked. Do not weaken checks or repeatedly reinstall project dependencies to bypass an agent sandbox restriction.

## Infrastructure smoke times out

Observed: the first probe showed healthy containers but Python raised `TimeoutExpired` while waiting for Compose to finish. Healthy progress messages alone do not prove the persistence/privacy assertions ran.

The current script separates image pulls (600 seconds) from startup and recreation (180-second readiness waits, 240-second outer process limits). Docker lifecycle output streams directly; database/S3 query output remains captured. The exact cause of the original Windows stall was not independently reproduced, but the updated script completed successfully on the user's host.

If a probe is still running, stop that probe with Ctrl+C before launching another. Inspect the active stage and services:

```powershell
docker compose ps
docker compose logs --tail 80
docker compose config --quiet
```

If the pull stage failed, check image-registry connectivity and Docker Desktop's available disk space. If startup failed, inspect the unhealthy service's logs for configuration, permissions or port conflicts. Fix the reported cause, then rerun:

```powershell
py -3 scripts/smoke-infra.py
```

Only the final success message establishes a passing smoke run. The script retains failure status for timeouts, unhealthy services, failed persistence checks and unexpected anonymous access; extending a budget must not turn them into passes.

## PostgreSQL cascade notice, authentication or storage failure

Observed message: `NOTICE: drop cascades to table p01_smoke_....probe`. This is normal cleanup of the script's uniquely named temporary schema/table. It is not an error when followed by the success message.

Potential authentication failure after changing local credentials: initialized database volumes retain their existing users/passwords. Changing Compose initialization variables does not rewrite those stored credentials. Reconcile the local configuration with the existing volume's credentials; do not delete volumes as a general repair step.

If persistence or anonymous-access assertions fail, keep the failure output and inspect the service logs and mounted configuration. `infra/local/s3.json` enables authenticated S3 access; `infra/local/filer.toml` persists object metadata. Do not remove those files, allow anonymous reads or bypass the assertions to make the probe pass.

The probe may leave its uniquely named synthetic fixtures after failure. Investigate before removing anything; existing application/developer data is not a test fixture. `docker compose down` keeps volumes. Adding `--volumes` deletes the stack's development data and is appropriate only when you intentionally want that reset.

## Browser cannot connect or a port is already in use

Potential symptoms: the connection screen reports failure, Vite exits because its strict port is occupied, or Spring reports an address/port binding error.

With both applications running:

```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/v1/health
Invoke-RestMethod http://127.0.0.1:5173/api/v1/health
npm.cmd run smoke:web
```

Both HTTP probes should return status UP. If the direct backend works but Vite's proxy does not, check `BACKEND_URL` in Vite's process environment/root `.env` and restart Vite. Spring's `SERVER_PORT` must be set in the backend process environment, not just in `.env`.

Identify listeners before stopping any process:

```powershell
Get-NetTCPConnection -State Listen -LocalPort 8080,5173,5432,27017,8333 -ErrorAction SilentlyContinue |
  Select-Object LocalAddress,LocalPort,OwningProcess
```

Stop only the instance you recognize, or intentionally change the relevant configuration. If you change the backend port, update the Vite proxy target to match and restart both processes. A PowerShell environment variable set in one terminal is not automatically set in another.

To verify recovery, stop the backend, refresh the page to trigger a request, confirm the failure message, restart the backend and click Try again. The current screen does not poll continuously.

## CI, deliberate-failure checks or tracked artifacts fail

Potential CI-only failures should be diagnosed using the exact failing job/step in **Actions → Foundation checks**. The workflow runs on pull requests and pushes to `main`; merely pushing another branch without a pull request does not trigger this workflow.

The deliberate-failure scripts now select Windows or POSIX launchers and require a passing baseline. Windows uses a directory junction for the temporary dependency link. Use `npm.cmd run verify:gates` and `node scripts/verify-gates.mjs --backend` from PowerShell, or the corresponding npm command on Linux/macOS. Their expected-failure handling accepts normal nonzero exit codes, including TypeScript's code 2. A spawn failure or a failed baseline is not a successful demonstration. The user supplied passing real Windows web/shared and backend gate transcripts. user subsequently reported GitHub Linux CI passed; prior controlled checks alone were not a replacement for those real runs. These verification commands do not require Spring Boot or Vite to stay running.

If a future formatter input directory is added, ensure it is included in the gate's disposable-copy scope. If Linux reports `Permission denied` for `./services/identity-service/mvnw`, ensure the executable bit is committed. After adding the wrapper to Git, this records the executable bit even from a Windows checkout:

```powershell
git update-index --chmod=+x services/identity-service/mvnw
```

Also check exact filename/import casing for Linux-only resolution failures.

If a backend launch reports an invalid/corrupt cached Wrapper JAR, with Maven stopped delete only that downloaded JAR, then retry the wrapper. Its source/configuration must remain. The Windows bootstrap now downloads to a temporary file and renames after success. Run `npm.cmd run verify:wrapper` from Windows PowerShell to check an expected failed download, removal of leftover partial data and a successful retry in a disposable directory. A failed retry or leftover cache file must fail the check. This is a controlled failed-download recovery scenario, not a simulation of every possible process termination.

Check ignored artifacts before committing:

```powershell
git check-ignore -v node_modules apps/web/dist packages/shared/dist services/identity-service/target
git check-ignore -v services/identity-service/.mvn/wrapper/maven-wrapper.jar
git status --short
```

Commit the root `package-lock.json`, source, documentation and synthetic fixtures. Exclude generated downloads, caches, logs, build outputs and real environment files. `.gitignore` does not untrack an already committed file; review the index if something was previously added. Never force-add a real secret to bypass ignore rules.

## Wrapper recovery check fails silently on retry

Observed in the real Windows verifier: expected download-failure cleanup passed, then the fresh Maven Central retry failed with empty output. Inspection found that successful rename was followed by an unconditional removal of the now-absent temporary file. Even with its error hidden, that cleanup can make `powershell.exe -Command` return failure based on its final command status. See [PowerShell exit-code behavior](https://learn.microsoft.com/en-us/powershell/module/microsoft.powershell.core/about/about_powershell_exe?view=powershell-5.1#-command).

The bootstrap now removes partial data only when it exists, and reaches explicit `exit 0` only after successful download/rename/cleanup. Download or real cleanup errors remain terminating failures. Verifier errors now include exit status, signal and explicit empty-output markers. Rerun only `npm.cmd run verify:wrapper`; the already-passing web/backend gate results remain valid. Keep the application servers stopped or running as convenient; this check uses a disposable directory and does not connect to the app.

## GitHub Maven Wrapper download returns HTTP 429

Observed after an earlier successful CI run: `./services/identity-service/mvnw --batch-mode verify` stopped with `curl: (22) The requested URL returned error: 429`, before Maven output. The shell launcher downloads the pinned wrapper JAR from Maven Central; the download was rate-limited. This is separate from Java compilation or application test failures.

The Unix launcher now uses curl’s [transient-error retries](https://curl.se/docs/manpage.html#--retry): five retries with exponential backoff, honoring `Retry-After`. A 180-second retry-start budget and a 120-second per-transfer limit bound the download (an in-flight final transfer may extend total time to approximately five minutes). The final JAR is installed only after a successful nonempty download; failed/empty downloads remove the temporary file and fail the job. Existing cached JARs bypass the download. Dependency pins and validation gates remain unchanged.

Commit and push the launcher change, then rerun the workflow against that new commit. Rerunning an old commit uses its old launcher. Persistent rate limiting can still exhaust retries; wait and retry the affected job rather than disabling checks or committing downloaded JARs. The follow-up CI result has not yet been supplied.

## What to include when reporting a new failure

Provide the exact command, whether it ran in Windows or WSL/Linux, Node/npm/Maven Java versions, the first relevant error and the failed CI job/step if applicable. For infrastructure failures, include `docker compose ps` and the relevant service's recent logs. Redact real tokens, credentials and personal data. Keep phase status partial until the required check actually passes; preserve the original failure and the later successful evidence.
