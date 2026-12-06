import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  createAndroidJavaEnvironment,
  isSupportedAndroidJavaVersion,
} from '../config/android-java.cjs';

test('Android selects its own JDK without changing the backend environment', () => {
  const original = {
    JAVA_HOME: '/tools/backend-java-27',
    ANDROID_JAVA_HOME: '/tools/android-java-26',
    PATH: '/usr/bin',
    ANDROID_API_URL: 'http://127.0.0.1:9080',
  };
  const selected = createAndroidJavaEnvironment(original, 'linux', () => false);
  assert.equal(selected.JAVA_HOME, '/tools/android-java-26');
  assert.equal(selected.PATH, '/tools/android-java-26/bin:/usr/bin');
  assert.equal(selected.ANDROID_API_URL, original.ANDROID_API_URL);
  assert.equal(original.JAVA_HOME, '/tools/backend-java-27');
  assert.equal(original.PATH, '/usr/bin');
});

test('Windows finds the pinned Oracle installation and avoids duplicate PATH keys', () => {
  const home = 'C:\\Program Files\\Java\\jdk-26.0.2.1';
  const selected = createAndroidJavaEnvironment(
    {
      ProgramFiles: 'C:\\Program Files',
      JAVA_HOME: 'C:\\Program Files\\Java\\jdk-27.0.1.1',
      Path: 'C:\\Windows\\System32',
    },
    'win32',
    (candidate) => candidate === home,
  );
  assert.equal(selected.JAVA_HOME, home);
  assert.equal(selected.Path, `${home}\\bin;C:\\Windows\\System32`);
  assert.deepEqual(
    Object.keys(selected).filter((key) => key.toLowerCase() === 'path'),
    ['Path'],
  );
});

test('CI can supply JAVA_HOME and machines without a selected home retain PATH discovery', () => {
  const ci = createAndroidJavaEnvironment(
    { JAVA_HOME: '/ci/java-26', PATH: '/usr/bin' },
    'linux',
    () => false,
  );
  assert.equal(ci.JAVA_HOME, '/ci/java-26');
  assert.equal(ci.PATH, '/ci/java-26/bin:/usr/bin');
  assert.deepEqual(
    createAndroidJavaEnvironment({ PATH: '/usr/bin' }, 'linux', () => false),
    { PATH: '/usr/bin' },
  );
});

test('Windows also discovers the installer major-version directory', () => {
  const home = 'C:\\Program Files\\Java\\jdk-26';
  const selected = createAndroidJavaEnvironment(
    { Path: 'C:\\Windows' },
    'win32',
    (candidate) => candidate === home,
  );
  assert.equal(selected.JAVA_HOME, home);
  assert.equal(selected.Path, `${home}\\bin;C:\\Windows`);
});

test('Windows reuses the existing JDK 21 when the preferred native JDK is absent', () => {
  const home = 'C:\\Program Files\\Java\\jdk-21';
  const selected = createAndroidJavaEnvironment(
    { JAVA_HOME: 'C:\\Program Files\\Java\\jdk-27.0.1.1', Path: 'C:\\Windows' },
    'win32',
    (candidate) => candidate === home,
  );
  assert.equal(selected.JAVA_HOME, home);
  assert.equal(selected.Path, `${home}\\bin;C:\\Windows`);
});

test('native release validation accepts the installed local release and pinned CI release but rejects backend Java', () => {
  assert.equal(isSupportedAndroidJavaVersion('21.0.2'), true);
  assert.equal(isSupportedAndroidJavaVersion('26.0.2.1'), true);
  assert.equal(isSupportedAndroidJavaVersion('27.0.1.1'), false);
  assert.equal(isSupportedAndroidJavaVersion(undefined), false);
});
