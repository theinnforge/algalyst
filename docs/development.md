# Developer local setup

[Troubleshooting](troubleshooting.md) · [Current implementation status](implementation/status.md) · [Verification evidence](implementation/reports/P01.md)

This guide sets up the P01 backend, web application, shared TypeScript package and synthetic local infrastructure. Windows PowerShell is the locally verified workflow. Linux/macOS equivalents are listed below; GitHub Actions runs the Linux checks. Android and business features belong to later phases.

## Prerequisites

Install the tools below, then open a new terminal so PATH changes take effect. Docker Desktop must be running with Linux containers selected.

| Tool                   | Required selection or purpose                                                      | Check in PowerShell                           |
| ---------------------- | ---------------------------------------------------------------------------------- | --------------------------------------------- |
| Git                    | Clone the repository and review changes                                            | `git --version`                               |
| Node.js                | Exact version in [`.node-version`](../.node-version), currently 26.14.0            | `node --version`                              |
| npm                    | Exact version in [`package.json`](../package.json), currently 12.2.3               | `npm.cmd --version`                           |
| JDK, including `javac` | Version in [`.java-version`](../.java-version), currently 27.0.1.1                 | `java -version` and `javac -version`          |
| Docker with Compose v2 | Run the local Linux services                                                       | `docker version` and `docker compose version` |
| Python 3               | Standard-library infrastructure smoke script; verified on Windows with Python 3.12 | `py -3 --version`                             |
| curl                   | Signed local S3 probes; Windows executable, not a PowerShell alias                 | `curl.exe --version`                          |

`docker version` must show server details as well as client details. A standalone Maven installation is unnecessary: the repository includes pinned Maven Wrapper launchers. Unix bootstrap uses curl; Windows bootstrap uses PowerShell. The first backend command downloads the pinned wrapper and Maven distribution, so allow access to Maven Central.

If npm differs from the repository pin, with the correct Node version active run:

```powershell
npm.cmd install --global npm@12.2.3
```

`JAVA_HOME`, when set, must point to the JDK directory, not its `bin` directory. Maven's `--version` output below is the authoritative check of the JDK it actually selected. See [Java selection troubleshooting](troubleshooting.md#maven-reports-release-version-27-not-supported).

## Clone and install

Replace `YOUR_REPOSITORY_URL` with the GitHub clone URL. Run each command only after the previous one succeeds.

```powershell
git clone "YOUR_REPOSITORY_URL" algalyst
cd algalyst
npm.cmd ping
npm.cmd ci
.\apps\backend\mvnw.cmd --version
.\apps\backend\mvnw.cmd --batch-mode verify
npm.cmd run check
```

Expect registry `PONG`, Maven selecting Java 27, backend `BUILD SUCCESS`, and a passing npm check sequence. The current npm suite has seven React tests and two shared tests. The first install/build can take longer because dependencies are downloaded.

Use `npm ci` for a normal clone: the root [lockfile](../package-lock.json) is already present. `npm install` is for intentional dependency changes and regenerates the lockfile. Do not bypass engine or peer-dependency checks to make an incompatible dependency set install.

## Start local infrastructure

From the repository root:

```powershell
docker compose config --quiet
docker compose pull
docker compose up -d --pull never --wait --wait-timeout 180
docker compose ps
```

The [Compose configuration](../compose.yaml) creates these development services with named persistent volumes:

| Service      | Host endpoint           | Purpose                                    |
| ------------ | ----------------------- | ------------------------------------------ |
| PostgreSQL   | `127.0.0.1:5432`        | Transactional database foundation          |
| MongoDB      | `127.0.0.1:27017`       | Flexible content storage foundation        |
| SeaweedFS S3 | `http://127.0.0.1:8333` | Authenticated local object-storage testing |

The checked-in local credentials are deliberately synthetic fixtures, not production secrets. No AWS account or external provider keys are needed for P01. The health endpoint currently runs independently of these services; successful health alone does not verify storage.

## Environment settings

Defaults work without creating an environment file. If overrides are needed and `.env` does not already exist:

```powershell
Copy-Item .env.example .env
```

| Variable         | Default                 | Consumer                               |
| ---------------- | ----------------------- | -------------------------------------- |
| `JAVA_HOME`      | Java available on PATH  | Maven Wrapper; selects the JDK         |
| `SERVER_ADDRESS` | `127.0.0.1`             | Spring process environment             |
| `SERVER_PORT`    | `8080`                  | Spring process environment             |
| `BACKEND_URL`    | `http://127.0.0.1:8080` | Vite server environment or root `.env` |
| `WEB_URL`        | `http://127.0.0.1:5173` | Web smoke script process environment   |

Spring does not load the root `.env` file: set its variables in the backend terminal. Vite reads `BACKEND_URL` on its server; restart Vite after changing it. Variables set in one PowerShell terminal do not automatically appear in another. Never put secrets in `VITE_` variables, which are exposed to the browser.

## Run the backend and web app

Open separate PowerShell terminals, each in the repository root. Keep the two application terminals running.

Backend terminal:

```powershell
.\apps\backend\mvnw.cmd spring-boot:run
```

Web terminal:

```powershell
npm.cmd run dev
```

Open `http://127.0.0.1:5173`. The page should say **Connected to Algalyst.** The backend health URL is `http://127.0.0.1:8080/api/v1/health`, returning only `{"status":"UP"}`. Vite forwards `/api` requests to the backend; production routing belongs to a later phase.

## Verify the setup

Run these in a third terminal at the repository root:

```powershell
npm.cmd run check
.\apps\backend\mvnw.cmd --batch-mode verify
npm.cmd run smoke:web
py -3 scripts/smoke-infra.py
```

| Check                | Passing result                                                                              |
| -------------------- | ------------------------------------------------------------------------------------------- |
| `npm.cmd run check`  | Formatting, lint, both workspace type checks/builds and all nine tests pass                 |
| Backend `verify`     | Formatting, static analysis, compilation, HTTP tests and packaging end with `BUILD SUCCESS` |
| `smoke:web`          | `Web entry point and Vite → backend health smoke passed.`                                   |
| Infrastructure smoke | `PostgreSQL, MongoDB, and private S3 data survived container recreation.`                   |

The infrastructure script pulls pinned images with a separate ten-minute budget, streams Docker output and applies a three-minute readiness wait with a four-minute outer process limit. It creates uniquely named synthetic fixtures, recreates containers without deleting volumes, verifies data persistence and anonymous S3 denial, then removes its fixtures on success. It can temporarily interrupt local database connections. A failed run may retain synthetic fixtures for inspection; see [infrastructure troubleshooting](troubleshooting.md#infrastructure-smoke-times-out).

Also perform the browser recovery journey: stop the backend with Ctrl+C, refresh the page and confirm a safe failure message, restart the backend, then click **Try again** and confirm reconnection. The page does not continuously poll; stopping the backend alone does not update an already displayed connected state.

## Linux, macOS and WSL commands

Use a separate checkout and dependency installation per operating system. Do not reuse Windows-installed `node_modules` from WSL. WSL needs its own Linux Node/JDK and Docker Desktop integration for its distro.

| Windows PowerShell                            | Linux/macOS/WSL equivalent                |
| --------------------------------------------- | ----------------------------------------- |
| `npm.cmd ci`                                  | `npm ci`                                  |
| `npm.cmd run check`                           | `npm run check`                           |
| `.\apps\backend\mvnw.cmd --batch-mode verify` | `./apps/backend/mvnw --batch-mode verify` |
| `.\apps\backend\mvnw.cmd spring-boot:run`     | `./apps/backend/mvnw spring-boot:run`     |
| `npm.cmd run dev`                             | `npm run dev`                             |
| `npm.cmd run smoke:web`                       | `npm run smoke:web`                       |
| `py -3 scripts/smoke-infra.py`                | `python3 scripts/smoke-infra.py`          |

## CI and deliberate-failure checks

The [Foundation checks workflow](../.github/workflows/ci.yml) runs on pull requests and pushes to `main`. Both Java jobs resolve the latest Oracle JDK within major 27, then enforce the exact installed `java.version` against `.java-version`. This avoids the action's incompatible four-part Oracle lookup without silently changing the required patch. An upstream patch change requires a deliberate pin update and verification. In GitHub, open **Actions → Foundation checks** and require the `web`, `backend` and `integration` jobs to pass for the commit being reviewed.

Run the deliberate-failure checks locally from Windows PowerShell:

```powershell
npm.cmd run verify:gates
node scripts/verify-gates.mjs --backend
npm.cmd run verify:wrapper
```

Run one command at a time. The gate checks select the Windows `.cmd` launchers and use directory junctions for their disposable copies, so administrator-only symbolic-link creation is unnecessary. The same gate commands without `.cmd` run on Linux/macOS; GitHub runs them on Linux from clean checkouts. The Windows-only `verify:wrapper` check uses a temporary directory, an intentionally unreachable local download URL and a leftover partial-file fixture, then retries Maven Central. It must report failed-download cleanup and successful retry; an expected first download failure is part of this test. It never modifies the real wrapper cache.

The two gate scripts first require a passing baseline, then inject formatting, lint/static analysis, type/compile, build and test faults into disposable copies. The original working tree is not edited. Expected faults must be rejected; missing tools or a failing baseline are not proof of working gates.

The wrapper check requires network access to Maven Central and the configured JDK. All three scripts print an explicit final success message; a failed command must be fixed before continuing. These local checks reuse installed dependencies; a clean checkout must still be verified in CI. GitHub CI runs on pull requests and updates to main. P01's `web`, `backend` and `integration` jobs have passed; future changes must keep the required checks passing.

P01 verification is complete: local web/shared and backend checks, real container persistence/privacy and proxy smoke, deliberate-fault demonstrations, Windows wrapper recovery and all three GitHub CI jobs passed. The user also verified browser stop/refresh/restart/Try again recovery. The gate/wrapper checks do not require running application servers; backend tests manage their own test server. Consult [current status](implementation/status.md) and the [completion report](implementation/reports/P01.md) for evidence and provenance.

## Stop and restart

Use Ctrl+C in each application terminal. To stop local services while retaining data:

```powershell
docker compose down
```

Start them again with the infrastructure commands above. `docker compose down --volumes` deletes development data and is not a routine troubleshooting step.

## Formatting, dependency changes and Git hygiene

Use `npm.cmd run format` for web/shared/config formatting. For Java formatting use `.\apps\backend\mvnw.cmd spotless:apply`, then rerun backend verification.

Fresh setup uses the checked-in pins and lockfile. When intentionally introducing or updating a dependency, select the latest stable compatible release, including non-LTS releases; exclude previews and floating image tags. Verify upstream releases, update exact pins/lockfiles and rerun affected checks. `npm.cmd run versions:check` checks direct npm dependencies against current registry tags; it is a maintenance check, not a prerequisite that changes a clean install. Spring-managed dependencies follow the selected BOM; surface compatibility conflicts instead of forcing unverified overrides.

Commit source, configuration, documentation, the root `package-lock.json`, `.env.example` and synthetic local fixtures. Real `.env` files, `node_modules`, build outputs, logs, Python caches and downloaded Maven Wrapper artifacts are ignored. Use `git status --short` before committing. Troubleshooting output should omit real credentials, tokens and private data.

## Dependency snapshot and module boundaries

The versions below record the initial selection checked on 2026-12-05. Active manifests, version files and the lockfile remain authoritative as the project evolves.

| Component                            | Selected version | Release source                                                                                                                                                                 |
| ------------------------------------ | ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Java                                 | 27.0.1.1         | [Java releases](https://ops.java/releases/)                                                                                                                                    |
| Spring Boot                          | 4.2.0            | [Release](https://github.com/spring-projects/spring-boot/releases/tag/v4.2.0), [Java compatibility](https://docs.spring.io/spring-boot/system-requirements.html)               |
| Maven / Maven Wrapper                | 3.9.16 / 3.3.4   | [Maven](https://maven.apache.org/download.cgi), [Wrapper](https://github.com/apache/maven-wrapper/releases/tag/maven-wrapper-3.3.4)                                            |
| Node / npm                           | 26.14.0 / 12.2.3 | [Node](https://nodejs.org/en/download/current/), [npm registry](https://registry.npmjs.org/npm/latest)                                                                         |
| React / React DOM                    | 19.3.1           | [React registry](https://registry.npmjs.org/react/latest)                                                                                                                      |
| TypeScript                           | 7.0.2            | [Registry](https://registry.npmjs.org/typescript/latest)                                                                                                                       |
| Vite / React plugin                  | 8.4.1 / 6.3.1    | [Vite registry](https://registry.npmjs.org/vite/latest), [plugin](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react/package.json)                    |
| Vitest / jsdom                       | 5.1.2 / 31.0.1   | [Vitest registry](https://registry.npmjs.org/vitest/latest), [jsdom](https://github.com/jsdom/jsdom/releases/tag/v31.0.1)                                                      |
| React / React DOM types              | 19.3.3 / 19.3.0  | [React types](https://www.npmjs.com/package/@types/react), [DOM types](https://www.npmjs.com/package/@types/react-dom)                                                         |
| Oxlint / Prettier                    | 1.96.0 / 3.10.2  | [Oxlint](https://github.com/oxc-project/oxc/releases/tag/oxlint_v1.96.0), [Prettier](https://github.com/prettier/prettier/releases/tag/3.10.2)                                 |
| Spotless / Google Java Format        | 3.12.0 / 2.0.0   | [Spotless](https://github.com/diffplug/spotless/releases/tag/maven/3.12.0), [formatter](https://github.com/google/google-java-format/releases/tag/v2.0.0)                      |
| Maven Checkstyle plugin / Checkstyle | 3.6.0 / 14.5.0   | [Plugin](https://maven.apache.org/plugins/maven-checkstyle-plugin/dependency-info.html), [Checkstyle](https://github.com/checkstyle/checkstyle/releases/tag/checkstyle-14.5.0) |
| PostgreSQL / MongoDB                 | 19.0 / 8.3.17    | [PostgreSQL](https://www.postgresql.org/support/versioning/), [MongoDB](https://www.mongodb.com/docs/manual/release-notes/8.3/)                                                |
| Local S3 storage                     | SeaweedFS 4.56   | [Release](https://github.com/seaweedfs/seaweedfs/releases/tag/4.56)                                                                                                            |

- `apps/backend`: one Spring Boot process. New business modules belong under `com.algalyst` and collaborate through explicit interfaces, without accessing each other's persistence internals. Only the health module exists now; domain schemas, Flyway and database adapters arrive in P03.
- `apps/web`: platform UI and an API adapter; components do not embed network requests. Web and Android keep separate UI components.
- `packages/shared`: platform-independent API types and validation. Source exports are consumed by Vite and later React Native; `build` also checks declaration emission. No DOM, React or Node dependency belongs here.
- [OpenAPI](../apps/backend/openapi.yaml) and `HealthResponse` in the shared package describe the same public health contract. Keep both aligned as APIs arrive.
- `compose.yaml` and `infra/local`: synthetic local infrastructure, not staging or production configuration. Only database and S3 client ports are published, all on loopback. SeaweedFS's internal services are not published; its data and filer metadata both persist in the named object volume.
