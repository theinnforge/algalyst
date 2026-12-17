import { spawnSync } from 'node:child_process';
import {
  cp,
  mkdtemp,
  readFile,
  rm,
  symlink,
  mkdir,
  writeFile,
} from 'node:fs/promises';
import { createRequire } from 'node:module';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import {
  createAndroidJavaEnvironment,
  isSupportedAndroidJavaVersion,
} from '../apps/android/config/android-java.cjs';
import { createAndroidSdkEnvironment } from '../apps/android/config/android-sdk.cjs';
import { getNativeInvocation } from '../apps/android/config/native-process.cjs';

const repository = fileURLToPath(new URL('../', import.meta.url));
const app = join(repository, 'apps/android');
const windows = process.platform === 'win32';
const mode = process.argv[2];
if (!['prebuild', 'run', 'check', 'gates'].includes(mode))
  throw new Error('Expected prebuild, run, check or gates.');
const native = JSON.parse(
  await readFile(join(app, 'native-toolchain.json'), 'utf8'),
);
const environment = createAndroidSdkEnvironment(
  createAndroidJavaEnvironment(
    ['prebuild', 'run'].includes(mode)
      ? process.env
      : {
          ...process.env,
          APP_ENV: 'development',
          ANDROID_API_URL: 'http://127.0.0.1:8080',
          CI: '1',
        },
  ),
);
console.log(`Android SDK: ${environment.ANDROID_HOME}`);

function run(command, args, cwd, inheritStdio = false) {
  const invocation = getNativeInvocation(
    command,
    args,
    process.platform,
    environment.ComSpec || environment.COMSPEC || 'cmd.exe',
  );
  const result = spawnSync(invocation.file, invocation.args, {
    cwd,
    env: environment,
    encoding: 'utf8',
    timeout: 1200000,
    maxBuffer: 16 * 1024 * 1024,
    stdio: inheritStdio ? 'inherit' : 'pipe',
    shell: false,
  });
  return result;
}

function requireSuccess(result, name) {
  if (result.error || result.status !== 0) {
    throw new Error(
      `${name} failed\n${result.error ?? ''}\n${result.stdout ?? ''}\n${result.stderr ?? ''}`,
    );
  }
  if (result.stdout) process.stdout.write(result.stdout);
  if (result.stderr) process.stderr.write(result.stderr);
}

const javaCommand = environment.JAVA_HOME
  ? join(environment.JAVA_HOME, 'bin', windows ? 'java.exe' : 'java')
  : 'java';
const java = run(
  javaCommand,
  ['-XshowSettings:properties', '-version'],
  repository,
);
if (java.error || java.status !== 0)
  requireSuccess(java, 'Android Java discovery');
const actualJava = `${java.stdout}\n${java.stderr}`.match(
  /\bjava.version = (\S+)/,
)?.[1];
if (!isSupportedAndroidJavaVersion(actualJava))
  throw new Error(
    `Android supports the pinned Java releases ${[native.javaVersion, ...native.additionalJavaVersions].join(' or ')}; found ${actualJava}. Select an existing supported JDK through ANDROID_JAVA_HOME or the documented standard installation locations. Backend Java remains controlled by .java-version.`,
  );
console.log(`Android Java ${actualJava} selected.`);

const gradle = windows ? 'gradlew.bat' : './gradlew';
const gradleArgs = ['--no-daemon', '--console=plain'];
// Retry cached missing metadata only after a CI repository-resolution failure.
if (process.env.CI_REFRESH_DEPENDENCIES === '1')
  gradleArgs.push('--refresh-dependencies');
// Pass a CLI property so it overrides the generated four-ABI default.
if (process.env.ANDROID_CI_SINGLE_ABI === '1')
  gradleArgs.push('-PreactNativeArchitectures=arm64-v8a');
if (['prebuild', 'run', 'check'].includes(mode)) {
  const requireFromApp = createRequire(join(app, 'package.json'));
  requireSuccess(
    run(
      process.execPath,
      [
        requireFromApp.resolve('expo/bin/cli'),
        'prebuild',
        '--platform',
        'android',
        '--no-install',
        '--template',
        native.template,
      ],
      app,
    ),
    'Expo prebuild',
  );
  const wrapper = await readFile(
    join(app, 'android/gradle/wrapper/gradle-wrapper.properties'),
    'utf8',
  );
  if (!wrapper.includes(`gradle-${native.gradle}-bin.zip`))
    throw new Error(
      'Generated Gradle wrapper does not match native-toolchain.json.',
    );
  if (mode === 'check') {
    console.log(
      'Running Android lint, native unit-test task and debug build...',
    );
    requireSuccess(
      run(
        gradle,
        [
          ...gradleArgs,
          ':app:lintDebug',
          ':app:testDebugUnitTest',
          ':app:assembleDebug',
        ],
        join(app, 'android'),
        true,
      ),
      'Android native checks',
    );
  }
  if (mode === 'run')
    requireSuccess(
      run(
        process.execPath,
        [requireFromApp.resolve('expo/bin/cli'), 'run:android', '--device'],
        app,
        true,
      ),
      'Android device build and launch',
    );
  console.log(
    mode === 'check'
      ? 'Android lint, native unit-test task and debug build passed.'
      : mode === 'run'
        ? 'Android device build and launch completed.'
        : 'Pinned Android project generated.',
  );
} else {
  const scratch = await mkdtemp(join(tmpdir(), 'algalyst-android-gates-'));
  try {
    for (const path of [
      'apps/android',
      'packages/shared',
      'package.json',
      'tsconfig.base.json',
    ]) {
      await cp(join(repository, path), join(scratch, path), {
        recursive: true,
        filter: (source) =>
          !/(?:^|[/\\])(?:node_modules|build|\.gradle|\.expo|\.cxx|\.kotlin|dist)(?:[/\\]|$)/.test(
            source,
          ),
      });
    }
    await symlink(
      join(repository, 'node_modules'),
      join(scratch, 'node_modules'),
      windows ? 'junction' : 'dir',
    );
    const nativeRoot = join(scratch, 'apps/android/android');
    // Native checks already assemble the APK. This gate needs a passing Kotlin
    // baseline, not another full C++/APK build, before testing a Kotlin fault.
    console.log('Compiling the disposable Android Kotlin baseline...');
    requireSuccess(
      run(gradle, [...gradleArgs, ':app:compileDebugKotlin'], nativeRoot, true),
      'Disposable Android Kotlin baseline',
    );
    const faultDirectory = join(
      nativeRoot,
      'app/src/main/java/com/algalyst/gates',
    );
    await mkdir(faultDirectory, { recursive: true });
    await writeFile(
      join(faultDirectory, 'CompileFault.kt'),
      'package com.algalyst.gates\nval compileFault = AlgalystMissingBuildInput\n',
    );
    console.log(
      'Checking that the deliberate Kotlin compilation fault fails...',
    );
    const failed = run(
      gradle,
      [...gradleArgs, ':app:compileDebugKotlin'],
      nativeRoot,
    );
    if (
      failed.error ||
      failed.status === null ||
      failed.status === 0 ||
      !`${failed.stdout}\n${failed.stderr}`.includes(
        'AlgalystMissingBuildInput',
      )
    ) {
      throw new Error(
        `Native compile fault was not demonstrably rejected\n${failed.error ?? ''}\n${failed.stdout}\n${failed.stderr}`,
      );
    }
    console.log(
      'Android native build gate rejected the deliberate Kotlin compilation fault.',
    );
  } finally {
    await rm(scratch, {
      recursive: true,
      force: true,
      maxRetries: 3,
      retryDelay: 100,
    });
  }
}
