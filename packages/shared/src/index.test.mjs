import assert from 'node:assert/strict';
import { test } from 'node:test';
import { isHealthResponse } from './index.ts';

test('accepts the public application health response', () => {
  assert.equal(isHealthResponse({ status: 'UP' }), true);
});

test('rejects malformed or unexpected health responses', () => {
  for (const value of [null, undefined, 'UP', [], {}, { status: 'DOWN' }]) {
    assert.equal(isHealthResponse(value), false);
  }
});
