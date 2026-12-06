import assert from 'node:assert/strict';
import { test } from 'node:test';
import createConfig from '../app.config.js';

test('development, test and production identities and deep links are isolated', () => {
  const previous = {
    APP_ENV: process.env.APP_ENV,
    ANDROID_API_URL: process.env.ANDROID_API_URL,
  };
  try {
    const packages = new Set();
    const schemes = new Set();
    for (const environment of ['development', 'test', 'production']) {
      process.env.APP_ENV = environment;
      process.env.ANDROID_API_URL = 'https://example.test';
      const config = createConfig();
      packages.add(config.android.package);
      schemes.add(config.scheme);
      assert.equal(config.extra.environment, environment);
      assert.equal(config.extra.apiUrl, 'https://example.test');
      assert.equal(config.android.allowBackup, false);
      assert.equal(
        config.plugins.find(([name]) => name === 'expo-build-properties')[1]
          .android.usesCleartextTraffic,
        false,
      );
    }
    assert.equal(packages.size, 3);
    assert.equal(schemes.size, 3);
  } finally {
    for (const [key, value] of Object.entries(previous)) {
      if (value === undefined) delete process.env[key];
      else process.env[key] = value;
    }
  }
});
