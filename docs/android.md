# Expo Android setup

[Developer setup](development.md) · [P02 brief](implementation/reports/P02.md) · [P02 evidence](implementation/reports/P02.md)

P02 introduces Expo development builds and Continuous Native Generation (CNG). Native Android files are generated from a pinned template and config plugins; edit app configuration/plugins rather than generated files. The app uses shared API types and validation while retaining native UI. Local builds require no Expo account or cloud build service. Expo Go QR preview is available immediately; custom native physical-device verification and emulator instructions follow below. This setup is **partial**, with clean-install, custom-device and CI evidence still pending. Windows native lint, the unit-test task and debug APK build passed on 2026-12-06 (Oracle 21.0.2, Gradle 9.4.1).

For the complete daily Windows workflow, including the saved endpoint, backend and Expo terminals, optional web startup, and the verified failure/retry journey, see [Run Expo Go on your phone](development.md#run-expo-go-on-your-phone) in the local setup guide.

## Quick start — Expo Go and QR

For the current connectivity screen, install **Expo Go** on your Android phone, put the phone and Windows PC on the same Wi-Fi, and run from the repository root:

```powershell
npm.cmd run dev:android
```

Scan the terminal QR code using Expo Go. This command explicitly uses `expo start --go --lan`, so the installed development-client package does not change the launch target. It starts Metro without running prebuild, Gradle, Java, SDK installation or a native build. No dependency reinstall is needed for this script change. See [Expo's QR workflow](https://docs.expo.dev/get-started/start-developing/) and [launch target options](https://docs.expo.dev/more/expo-cli/#launch-target).

To connect to your local backend over Wi-Fi, first find your PC's Wi-Fi **IPv4 Address** with `ipconfig`. Replace `YOUR_PC_WIFI_IPV4` below with that address. In the backend terminal, use:

```powershell
$env:SERVER_ADDRESS = '0.0.0.0'
.\services\identity-service\mvnw.cmd spring-boot:run
```

In the Expo terminal, set the backend origin before starting Metro:

```powershell
$env:APP_ENV = 'development'
$env:ANDROID_API_URL = 'http://YOUR_PC_WIFI_IPV4:8080'
npm.cmd run dev:android
```

For example, if your PC's Wi-Fi address is `192.168.1.20`, use `http://192.168.1.20:8080`. Allow Node/Java connections on the Windows **Private** network when prompted. Check `http://YOUR_PC_WIFI_IPV4:8080/api/v1/health` in the phone's browser; it should return `{"status":"UP"}`. Restart Metro after changing configuration. The existing default `127.0.0.1` works with USB reverse mappings; on a phone using Wi-Fi it means the phone itself, so it cannot reach your PC's backend. Backend unavailability shows the app's recoverable failure screen and does not prevent Metro from loading the app.

### Save the Wi-Fi API address locally

Save your working address in `apps/android/.env.development.local`:

```dotenv
APP_ENV=development
ANDROID_API_URL=http://YOUR_PC_WIFI_IPV4:8080
```

Use your actual PC Wi-Fi IPv4 address. This file stays in the local checkout and is ignored by Git. Expo loads it automatically for development; `app.config.js` copies the public API origin into the app configuration. It is not loaded for production export. See [Expo environment file loading](https://docs.expo.dev/guides/environment-variables/#using-multiple-env-files-to-define-separate-environments). Keep credentials out of client configuration.

After saving it, stop Metro, open a fresh PowerShell in the repository root and run `npm.cmd run dev:android`. Existing shell variables take precedence over dotenv, so a fresh terminal verifies the saved file is actually being used. The backend must still be running and reachable. If the router later changes the PC's address, update the local file and restart Metro. Future development convenience: consider detecting the PC’s reachable LAN address automatically, with an explicit override for multiple adapters/VPNs. This is deferred, not implemented. Production must use an explicitly configured stable HTTPS API domain (for example `https://api.example.com`), provisioned for that environment; it must not discover or inherit a developer’s LAN IP. For a test environment, explicitly set its endpoint as documented below rather than reusing the development file.

Expo Go can preview the current shared health client and screen. It does not validate custom package IDs, native config plugins, app-specific deep links, release network policy or future custom native modules. Required custom native/device/CI acceptance remains pending. The previous custom Gradle 9.9.3 override failed on Kotlin metadata incompatibility. Native configuration has now returned to Expo’s pinned Gradle 9.4.1 with a separate supported Android JDK; Windows native lint/unit-test task/debug build now pass; custom-device, fault-gate and hosted CI verification remain pending. QR preview does not establish native build acceptance.

The separate development-client Metro command is `npm.cmd run dev:android:client`; it is for an already built/installed client and uses the existing USB/localhost workflow described below. `npm.cmd run android` still performs a native build and is not the Expo Go QR command.

## Prerequisites and selected versions

Use Node 26.14.0 and npm 12.2.3 from the repository pins. The backend uses Java 27.0.1.1 from `.java-version`; native Android builds accept the exact releases in `apps/android/native-toolchain.json`: the existing local Oracle 21.0.2 or the preferred/CI Oracle 26.0.2.1. Expo Go QR preview does not require an Android build JDK. Keep a separate dependency installation per OS.

| Component | Selection and source |
| --- | --- |
| Expo | 58.1.1, [published stable metadata](https://registry.npmjs.org/expo/latest) |
| React Native | 0.88.1, [Expo SDK compatibility set](https://github.com/expo/expo/blob/sdk-58/packages/expo/bundledNativeModules.json) |
| React | Android selects 19.3.0, matching Expo’s compatibility set. Web retains its own manifest selection. |
| Expo development client / constants / build properties | 58.0.22 / 58.0.16 / 58.0.12, selected from the SDK compatibility set |
| Native template | `expo-template-bare-minimum@58.0.37`, [source](https://github.com/expo/expo/blob/sdk-58/templates/expo-template-bare-minimum/package.json) |
| Gradle | 9.4.1, the [pinned Expo template wrapper](https://github.com/expo/expo/blob/sdk-58/templates/expo-template-bare-minimum/android/gradle/wrapper/gradle-wrapper.properties) |
| Android build JDK | Existing local Oracle 21.0.2 is explicitly supported for reuse. CI retains pinned Oracle 26.0.2.1. Both work within the [Gradle JVM compatibility range](https://docs.gradle.org/current/userguide/compatibility.html); Windows native checks passed with local Java 21.0.2; CI Java 26 verification remains pending. Backend Java stays 27.0.1.1. |
| Android | minimum API 24, compile API 37, target API 36, Build Tools 37.0.0; SDK-managed target selection follows the [Expo build-properties baseline](https://docs.expo.dev/versions/latest/sdk/build-properties/) |
| NDK / CMake | 27.1.12297006 / 3.31.6; NDK/AGP/Kotlin stay aligned with the Expo/React Native native dependency set |

Expo’s Gradle 9.4.1 cannot run on Java 27. The earlier attempt to force Gradle 9.9.3 introduced Kotlin 2.4 libraries incompatible with the framework’s Kotlin 2.2 plugin compiler; Gradle 9.8 also embeds Kotlin 2.4. The correction keeps Expo’s wrapper and framework-managed AGP/Kotlin set, and separates the native JDK from the backend. Preferred/CI Java 26.0.2.1 is the newest major supported by that wrapper; the user explicitly requested reuse of the existing local Java 21.0.2, which is also accepted. Windows native compilation passed with local Java 21.0.2 on 2026-12-06. Exact selections are in `apps/android/native-toolchain.json`; root `.java-version` and backend jobs stay unchanged.

### Install the Android build JDK once on Windows

The current machine already has Oracle JDK **21.0.2** at `C:\Program Files\Java\jdk-21`. Android scripts now discover and accept it automatically when the preferred native JDK is absent. **No new JDK download or global Java change is needed on this machine.** Backend Java remains 27.

To verify the existing native JDK directly:

```powershell
& 'C:\Program Files\Java\jdk-21\bin\java.exe' -version
```

The pinned accepted local release is recorded in `additionalJavaVersions`; native commands validate the actual executable release. This explicit local reuse preference supersedes the earlier instruction to download JDK 26. `ANDROID_JAVA_HOME` remains an optional override. The existing JDK 21 release was read from its installed `release` file; execution/build evidence is still pending.

For a fresh machine without a supported JDK, the preferred CI-matching installation is described below.

Download **Windows x64 Compressed Archive** for JDK **26.0.2.1** from the [Oracle archive](https://www.oracle.com/java/technologies/javase/jdk26-archive-downloads.html). Extract its JDK directory so this executable exists:

```text
C:\Program Files\Java\jdk-26.0.2.1\bin\java.exe
```

Verify it directly:

```powershell
& 'C:\Program Files\Java\jdk-26.0.2.1\bin\java.exe' -version
```

Expect version `26.0.2.1`. Using the ZIP avoids changing the global Java selection used by the backend. Android scripts automatically find this location, or the standard installer directory `C:\Program Files\Java\jdk-26` with the same exact release. For another installation location, set `ANDROID_JAVA_HOME` to its JDK directory before running a native command. On Linux/macOS, set `ANDROID_JAVA_HOME` or supply the pinned native JDK through `JAVA_HOME` in the native terminal.

The native runner constructs `JAVA_HOME`/PATH only for its child processes; it does not modify the parent terminal or backend setting. The executable release must match one of the explicit supported native releases before native work. `npm.cmd run android` now performs generation and Expo's device build under this same JDK selection, so a prebuild child cannot accidentally leave the actual device build on Java 27. Native verification remains pending until this installation and a real build succeed.

### Android SDK

Native commands automatically use an explicit `ANDROID_HOME`, accept an existing legacy `ANDROID_SDK_ROOT`, or discover `%LOCALAPPDATA%\Android\Sdk` on Windows. The selected directory is passed to child processes and printed before the build; no permanent terminal setting or generated `local.properties` edit is required for a standard installation. Missing/invalid locations fail before Gradle starts. For a custom location, set `ANDROID_HOME` to that SDK directory. The runner does not install SDK packages automatically.

Install Android Studio and SDK command-line tools, platform tools, and the selected packages using SDK Manager. Accept the SDK licenses interactively. In PowerShell:

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_JAVA_HOME = 'C:\Program Files\Java\jdk-21' # Existing local Oracle 21.0.2
$env:Path = "$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\emulator;$env:Path"
& "$env:ANDROID_JAVA_HOME\bin\java.exe" -version
node --version
npm.cmd --version
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" --licenses
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" "platforms;android-37.0" "build-tools;37.0.0" "ndk;27.1.12297006" "cmake;3.31.6" "platform-tools"
adb devices -l
```

Android Studio itself and platform-tools are host utilities; the generated wrapper and build SDK/tool versions are the reproducible build inputs. The native script validates the exact Android Java release before running Gradle. AGP and Kotlin versions are resolved by the pinned Expo/RN framework dependencies, rather than independently overridden.

## First dependency installation and checks

The root lockfile includes the Android workspace. Pinned `@types/node` and `@types/xcode` dev dependencies are included in the synchronized lockfile. The user confirmed `npm.cmd ci` and `npm.cmd run check` passed on Windows on 2026-12-06; Expo `install --check` also reported “Dependencies are up to date”; the source-fault verification also passed. Hosted CI remains pending. With the pinned Node/npm active and registry access available, run these commands from the repository root, one at a time:

```powershell
npm.cmd ping
npm.cmd ci
npm.cmd exec --workspace @algalyst/android -- expo install --check
npm.cmd run check
npm.cmd run check:android:native
npm.cmd run verify:gates
npm.cmd run verify:android:gates
```

Keep the root lockfile with the source. Ordinary clones use `npm ci`; use `npm install` and review the lockfile diff only when intentionally changing dependencies. Do not bypass engine/peer checks, disable diagnostics or remove tests to complete installation. Reconcile any Expo compatibility diagnostics before calling P02 complete.

`npm run check` covers root formatting/lint and every workspace's types, JavaScript/declaration builds and tests. Android `build` exports an Android JavaScript bundle with Metro, proving shared-source bundling. `check:android:native` generates Android from the exact template, checks the generated wrapper pin, then runs `:app:lintDebug`, `:app:testDebugUnitTest` and `:app:assembleDebug`. The native unit-test task may have no native tests yet; the behavioral tests are the Android Node tests and required device journey, not a claim of native unit coverage.

`verify:android:gates` requires the generated project from the preceding check. It copies the project into a disposable directory, requires a passing Kotlin compilation baseline, adds an unresolved Kotlin reference, and requires the compiler to reject that specific fault. Original source is untouched. Native checks deliberately use synthetic development configuration, irrespective of shell endpoint settings.

The `android` CI job sets `ANDROID_CI_SINGLE_ABI=1`, which passes `-PreactNativeArchitectures=arm64-v8a` to Gradle instead of compiling all four template architectures. This representative debug APK does not establish coverage of other ABIs; ordinary local/distribution configuration is unchanged. The native fault gate uses `:app:compileDebugKotlin` for both its clean baseline and deliberate fault, avoiding a second APK/C++ build. Native lint, unit-test task and one full debug APK build remain required.

The `android` CI job starts with `npm ci`, downloads the pinned Android JDK archive with its recorded SHA-256, installs selected SDK packages and runs formatting, lint, Android types/tests/export, native checks and the native gate demonstration. Existing web/backend/integration jobs remain required. CI must verify clean installation using the updated root lockfile. A CI APK build does not establish a device launch.

## Physical Android device

**Deferred by user decision, 2026-12-06:** run this custom-native journey once the app is fully built, as a P57 acceptance requirement before release. It no longer blocks P02 closure. Native package/storage/deep-link isolation and on-device network-policy enforcement are also deferred to P57. Earlier Expo Go evidence and native build checks remain separate verified results.

Enable Developer options and USB debugging on your phone, connect a USB data cable, and accept the computer's debugging prompt. `adb devices -l` must show `device`, not `unauthorized` or `offline`. With multiple devices, use `adb -s DEVICE_SERIAL` for each adb command and choose that device in Expo's prompt.

The local backend can remain bound to `127.0.0.1`. In a backend terminal, follow [backend startup](development.md#run-the-backend-and-web-app). In the device terminal:

```powershell
adb reverse tcp:8080 tcp:8080
adb reverse tcp:8081 tcp:8081
```

This maps the phone's loopback backend/Metro connections to Windows without exposing the backend on your LAN. Reverse mappings may need to be repeated after reconnecting USB or restarting adb.

In a separate terminal at the repository root:

```powershell
npm.cmd run dev:android:client
```

Keep Metro running. In the device terminal:

```powershell
npm.cmd run android
```

Choose your physical device. The command generates native Android using the pinned template, builds, installs and opens the development client. If the launcher does not connect automatically, enter `http://127.0.0.1:8081` in its development-server URL field. The installed debug APK is under `apps/android/android/app/build/outputs/apk/debug/` and requires Metro for JavaScript during development.

Verify these observations and supply the actual results for the phase report:

1. The app shows **Connected to Algalyst.** This requires the shared `isHealthResponse` validator to accept the real backend response.
2. Stop the backend and reload the app through the development menu. Loading changes to the safe failure message within the five-second request timeout. Do not expect a connected screen to poll automatically.
3. Restart the backend, tap **Try again**, and confirm connection recovery.
4. Close/reopen the app and confirm it can reconnect; check terminal/device output contains no private payloads or credentials.
5. Repeat with test configuration below. Confirm the app identity, deep-link scheme and endpoint differ, and that test does not fall back to the development endpoint.

Record OS/device model, Android version, commands, results and any failure output without device serials or personal data. Actual screen interaction, deep-link launch and network-policy enforcement remain device checks; Node configuration tests do not establish them.

## Emulator alternative

Use Android Studio Device Manager to create/start a phone AVD with a stable image supporting API 24 or newer. Select an image matching your host architecture and enable supported hardware acceleration. Alternatively list configured AVDs with `emulator -list-avds`, then run `emulator -avd YOUR_AVD_NAME` in a separate terminal. Wait until Android finishes booting.

Follow the same adb reverse, Metro and build steps above, selecting the emulator. USB reversal also works with an emulator, so the default backend URL stays `http://127.0.0.1:8080`. No hardcoded LAN IP or shared production endpoint is required. Emulator verification is pending and is an alternative to the required physical-device journey, not an additional claimed pass.

## Environment isolation and rebuilds

| Variable | Default / policy |
| --- | --- |
| `APP_ENV` | `development`; allowed: `development`, `test`, `production` |
| `ANDROID_API_URL` | Development defaults to `http://127.0.0.1:8080`. Test and production require an explicit HTTP(S) origin; production requires HTTPS. Credentials, paths, queries and fragments are rejected. |

These are public configuration, embedded as Expo `extra` values. Put no secrets in them, `.env` files or `EXPO_PUBLIC_*` settings. Only environment and API origin are copied into the application configuration. No provider credentials are required in P02.

Development uses package `com.algalyst.app.development` and scheme `algalyst-development`; test uses `.test` and `algalyst-test`; production reserves `com.algalyst.app` and `algalyst`. Different package IDs allow side-by-side installation with separate app storage. Release manifests deny cleartext HTTP; only non-production debug variants permit local HTTP. Rebuild whenever native configuration, environment identity, plugins or native dependencies change. This is configuration isolation, not a substitute for separately provisioned staging/production services.

Example test configuration against a second local backend listening on 9080:

```powershell
$env:APP_ENV = 'test'
$env:ANDROID_API_URL = 'http://127.0.0.1:9080'
adb reverse tcp:9080 tcp:9080
npm.cmd run android
```

Restart Metro with the same variables so its manifest/JavaScript configuration matches the installed native application. Confirm the test app fails when only port 8080 is serving. Restore development by removing both variables from the Metro and device terminals, restarting Metro and rebuilding:

```powershell
Remove-Item Env:APP_ENV -ErrorAction SilentlyContinue
Remove-Item Env:ANDROID_API_URL -ErrorAction SilentlyContinue
```

`npm run native:prebuild --workspace @algalyst/android` regenerates configuration without installation/build. The explicit `native:prebuild` name avoids npm's automatic `prebuild` lifecycle hook: ordinary `npm run build` exports JavaScript without requiring a native JDK or SDK. Native checks and device builds still generate their native projects explicitly. Generated native directories and `.expo` are ignored. Retain configuration/plugin changes and the npm lockfile in source control. Use a separate checkout if comparing independent native configurations simultaneously.

### Verify development and test isolation

Keep the working development backend on port 8080 running. This is a temporary verification procedure; leave the saved development environment file unchanged.

1. Stop Metro with Ctrl+C. In that Expo terminal, select test configuration with a different API port, substituting the current PC Wi-Fi address:

   ```powershell
   $env:APP_ENV = 'test'
   $env:ANDROID_API_URL = 'http://YOUR_PC_WIFI_IPV4:9080'
   npm.cmd run dev:android
   ```

2. Before starting a backend on port 9080, scan/reload in Expo Go. Expect **Unable to connect. Please try again.** even though the development backend on 8080 remains healthy. This checks that test configuration does not fall back to development.
3. Open a third PowerShell terminal at the repository root and start the separate test backend:

   ```powershell
   $env:SERVER_ADDRESS = '0.0.0.0'
   $env:SERVER_PORT = '9080'
   .\services\identity-service\mvnw.cmd spring-boot:run
   ```

4. Tap **Try again** in the app. Expect **Connected to Algalyst.** Stop only the test backend and repeat the app reload; expect failure while development remains running. This establishes which endpoint serves the app.
5. Stop Metro, remove the temporary overrides in its terminal, restart it and scan/reload:

   ```powershell
   Remove-Item Env:APP_ENV -ErrorAction SilentlyContinue
   Remove-Item Env:ANDROID_API_URL -ErrorAction SilentlyContinue
   npm.cmd run dev:android
   ```

   Expect connection to the development backend via the saved local file. Record each observation before marking environment isolation passed. Expo Go does not prove side-by-side native package IDs; those remain custom-native verification.

## Future native integrations

[Expo development builds](https://docs.expo.dev/develop/development-builds/introduction/) support custom native modules through CNG/config plugins. The later feature phases can add [SecureStore](https://docs.expo.dev/versions/latest/sdk/securestore/), Linking, Notifications and DocumentPicker. [Razorpay's React Native SDK](https://github.com/razorpay/react-native-razorpay) documents Expo installation; verify its then-current native/New Architecture compatibility and test-mode behavior in P29. None of these provider integrations or credentials are implemented or verified in P02. Rebuild the development client after adding native modules. Store publishing and cloud builds remain separate work.

## Troubleshooting

- **Android declaration errors:** user-approved exception, 2026-12-06: Android follows Expo’s compiler baseline with `skipLibCheck: true`, retaining strict checking of app/shared source and using RN’s default generated public API types. The earlier Node-global/legacy-type workaround caused ambient conflicts and was removed. Declaration files are not validated in the Android compilation; web/shared configuration is unchanged. No untyped shims or dependency patches are used. See [React Native’s guidance](https://reactnative.dev/docs/strict-typescript-api#keep-skiplibcheck-enabled). The root gate runner also checks intentional Android source type and strict-null failures; run it after a passing baseline. No reinstall is needed for this compiler-only correction.
- **npm engine/registry failures:** activate pinned Node/npm, verify `npm ping`, then repeat the first-install sequence. Keep the old lockfile as evidence; do not hand-author transitive integrity entries.
- **Build looks quiet after prebuild:** the previous native runner buffered Gradle output until completion. Native checks and the disposable baseline now stream output with a stage message. A run started before this fix continues buffering; leave it running and avoid starting another build that regenerates the same Android directory. Recent Gradle daemon logs and `.ninja_log` timestamps can distinguish native compilation progress from inactivity. The first build includes native compilation for multiple architectures.
- **Gradle download times out:** the config plugin now sets `networkTimeout=120000` (120 seconds) instead of the template’s 10 seconds. Rerun `npm.cmd run check:android:native` to regenerate the wrapper and retry; no manual cache deletion is needed for the observed timeout. Real download recovery remains pending.
- **Java/Gradle mismatch:** use an explicitly supported Android JDK (existing local 21.0.2 or preferred/CI 26.0.2.1) and Expo wrapper 9.4.1 from `native-toolchain.json`; `.java-version` controls the separate backend baseline. Verify the chosen native binary or set `ANDROID_JAVA_HOME`. Do not force Java 27 through a newer Gradle/Kotlin combination.
- **SDK not found:** standard Windows installations are discovered at `%LOCALAPPDATA%\Android\Sdk`. For another location set `ANDROID_HOME`; verify the directory exists and install/accept the selected SDK packages. Do not commit local SDK paths or `local.properties`. The native runner reports a missing location before starting Gradle.
- **Phone cannot connect:** confirm authorization with adb, restore both reverse mappings, keep backend/Metro running, and use the localhost development-server URL. If ports change, update configuration and mappings together.
- **Shared package cannot resolve:** install from repository root; keep `@algalyst/shared` in the Android workspace dependencies. Expo's default Metro configuration discovers npm workspaces; avoid a separate copied shared package or web UI imports.
- **Configuration appears stale:** restart Metro and regenerate/rebuild the development client. App identity and native network policy require a new native build.
