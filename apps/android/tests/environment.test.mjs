import assert from 'node:assert/strict';
import { test } from 'node:test';
import { resolveEnvironment } from '../config/environment.cjs';

test('development uses the USB-reversed backend; test and production require explicit endpoints', () => {
  assert.deepEqual(resolveEnvironment({}), {
    environment: 'development',
    apiUrl: 'http://127.0.0.1:8080',
  });
  assert.throws(() => resolveEnvironment({ APP_ENV: 'test' }));
  assert.throws(() => resolveEnvironment({ APP_ENV: 'production' }));
  assert.throws(() => resolveEnvironment({ APP_ENV: 'stagin' }));
  assert.deepEqual(
    resolveEnvironment({
      APP_ENV: 'test',
      ANDROID_API_URL: 'http://127.0.0.1:9080/',
    }),
    { environment: 'test', apiUrl: 'http://127.0.0.1:9080' },
  );
});

test('production requires HTTPS and endpoint values cannot carry credentials or paths', () => {
  for (const url of [
    'http://example.test',
    'https://user:secret@example.test',
    'https://example.test/api',
    'https://example.test?token=secret',
    'https://example.test#secret',
    'file:///tmp/api',
    'not a URL',
  ]) {
    assert.throws(() =>
      resolveEnvironment({ APP_ENV: 'production', ANDROID_API_URL: url }),
    );
  }
  assert.deepEqual(
    resolveEnvironment({
      APP_ENV: 'production',
      ANDROID_API_URL: 'https://example.test/',
    }),
    { environment: 'production', apiUrl: 'https://example.test' },
  );
});
