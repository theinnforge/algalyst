import assert from 'node:assert/strict';
import { test } from 'node:test';
import { configureWrapper } from '../config/gradle-wrapper.cjs';

test('regeneration replaces the short Gradle download timeout and retains other wrapper settings', () => {
  const original =
    'distributionUrl=https\\://services.gradle.org/distributions/gradle-9.4.1-bin.zip\nnetworkTimeout=10000\nvalidateDistributionUrl=true\nzipStorePath=wrapper/dists\n';
  const configured = configureWrapper(original);
  assert.match(configured, /^networkTimeout=120000$/m);
  assert.match(configured, /^validateDistributionUrl=true$/m);
  assert.match(configured, /^zipStorePath=wrapper\/dists$/m);
  assert.match(configured, /gradle-9\.4\.1-bin\.zip/);
  assert.equal(configureWrapper(configured), configured);
});

test('adds a missing timeout with Windows line endings and rejects malformed templates', () => {
  const configured = configureWrapper(
    'distributionUrl=old\r\nvalidateDistributionUrl=true\r\n',
  );
  assert.ok(configured.includes('networkTimeout=120000\r\n'));
  assert.equal(configureWrapper(configured), configured);
  assert.throws(
    () => configureWrapper('networkTimeout=10000\n'),
    /distributionUrl is missing/,
  );
});
