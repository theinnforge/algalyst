import assert from 'node:assert/strict';
import { test } from 'node:test';
import { isChallenge, isProfile, isSessionPage } from './index.ts';

const id = '12345678-1234-4234-8234-123456789012';

test('accepts only a complete current-user profile', () => {
  const profile = { id, phone: '+12025550123', version: 0 };
  assert.equal(isProfile(profile), true);
  for (const value of [
    null,
    {},
    { ...profile, id: 'bad' },
    { ...profile, phone: 'local' },
    { ...profile, version: -1 },
  ]) {
    assert.equal(isProfile(value), false);
  }
});

test('validates challenge expiry/cooldown without accepting an OTP payload', () => {
  const challenge = { id, expiresAt: 1797163500000, retryAt: 1797163260000 };
  assert.equal(isChallenge(challenge), true);
  assert.equal(isChallenge({ ...challenge, expiresAt: 'tomorrow' }), false);
  assert.equal(isChallenge({ ...challenge, retryAt: NaN }), false);
});

test('rejects malformed session pages before security screens consume them', () => {
  const session = {
    id,
    current: true,
    createdAt: 1,
    lastUsedAt: 2,
    expiresAt: 3,
  };
  const page = { items: [session], page: 0, size: 20, total: 1 };
  assert.equal(isSessionPage(page), true);
  assert.equal(
    isSessionPage({ ...page, items: [{ ...session, current: 'yes' }] }),
    false,
  );
  assert.equal(isSessionPage({ ...page, size: 101 }), false);
  assert.equal(isSessionPage({ ...page, total: -1 }), false);
});
