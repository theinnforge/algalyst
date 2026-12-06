import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createAndroidSdkEnvironment } from '../config/android-sdk.cjs';

test('Windows discovers the existing standard SDK without changing the caller environment', () => {
  const original = {
    LOCALAPPDATA: 'C:\\Users\\developer\\AppData\\Local',
    JAVA_HOME: 'C:\\Java\\jdk-21',
  };
  const sdk = 'C:\\Users\\developer\\AppData\\Local\\Android\\Sdk';
  const selected = createAndroidSdkEnvironment(
    original,
    'win32',
    (candidate) => candidate === sdk,
  );
  assert.equal(selected.ANDROID_HOME, sdk);
  assert.equal(selected.JAVA_HOME, original.JAVA_HOME);
  assert.equal(original.ANDROID_HOME, undefined);
});

test('an explicit SDK path is preserved and available to native child processes', () => {
  const selected = createAndroidSdkEnvironment(
    { ANDROID_HOME: '/opt/android/sdk', PATH: '/usr/bin' },
    'linux',
    (candidate) => candidate === '/opt/android/sdk',
  );
  assert.equal(selected.ANDROID_HOME, '/opt/android/sdk');
  assert.equal(selected.PATH, '/usr/bin');
});

test('the legacy SDK root setting can populate ANDROID_HOME', () => {
  const selected = createAndroidSdkEnvironment(
    { ANDROID_SDK_ROOT: '/ci/android/sdk' },
    'linux',
    (candidate) => candidate === '/ci/android/sdk',
  );
  assert.equal(selected.ANDROID_HOME, '/ci/android/sdk');
});

test('missing or invalid SDK locations fail before a Gradle build starts', () => {
  assert.throws(
    () => createAndroidSdkEnvironment({}, 'linux', () => false),
    /Android SDK location not found/,
  );
  assert.throws(
    () =>
      createAndroidSdkEnvironment(
        { ANDROID_HOME: '/missing/sdk' },
        'linux',
        () => false,
      ),
    /Android SDK location not found/,
  );
});
