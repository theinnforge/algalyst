import assert from 'node:assert/strict';
import { test } from 'node:test';
import { isApiError, isHealthResponse } from './index.ts';
import './auth.test.mjs';

test('accepts the public application health response', () => {
  assert.equal(isHealthResponse({ status: 'UP' }), true);
});

test('validates safe API error envelopes before clients consume them', () => {
  const error = {
    code: 'CONFLICT',
    message: 'The operation conflicts with the current state.',
    requestId: 'request-123',
    timestamp: 1797163200000,
  };
  assert.equal(isApiError(error), true);
  for (const value of [
    null,
    {},
    { ...error, requestId: 'unsafe\nvalue' },
    { ...error, timestamp: '2026-12-13' },
    { ...error, timestamp: NaN },
    { ...error, timestamp: -1 },
    { ...error, code: '' },
  ]) {
    assert.equal(isApiError(value), false);
  }
});

test('rejects malformed or unexpected health responses', () => {
  for (const value of [null, undefined, 'UP', [], {}, { status: 'DOWN' }]) {
    assert.equal(isHealthResponse(value), false);
  }
});
