import assert from 'node:assert/strict';
import { afterEach, test } from 'node:test';
import { authApi, AuthError } from '../src/api/auth.ts';
import { authMessage } from '../src/api/auth.ts';

const originalFetch = globalThis.fetch;
afterEach(() => {
  globalThis.fetch = originalFetch;
});
const id = '12345678-1234-4234-8234-123456789012';
const profile = { id, phone: '+12025550123', version: 0 };
const response = (value, status = 200) =>
  new Response(JSON.stringify(value), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
const unauthorized = () =>
  response(
    {
      code: 'AUTH_REQUIRED',
      message: 'private internal details',
      requestId: 'test',
      timestamp: 0,
    },
    401,
  );

test('state changes use CSRF and browser cookies without persisting authentication tokens', async () => {
  const requests = [];
  globalThis.fetch = async (url, options) => {
    requests.push([url, options]);
    if (url === '/api/v1/auth/csrf')
      return response({ headerName: 'X-CSRF-TOKEN', token: 'csrf-only' });
    return response({ id, expiresAt: 300000, retryAt: 60000 });
  };
  await authApi.requestCode('+12025550123', 'SMS');
  const post = requests.find(([url]) => url === '/api/v1/auth/request');
  assert.equal(post?.[1]?.headers?.['X-CSRF-TOKEN'], 'csrf-only');
  assert.equal(post?.[1]?.credentials, 'same-origin');
  assert.deepEqual(JSON.parse(post?.[1]?.body ?? ''), {
    phone: '+12025550123',
    channel: 'SMS',
  });
});

test('rate-limit responses preserve Retry-After and explain the actual wait', async () => {
  const before = Date.now();
  globalThis.fetch = async (url) => {
    if (url === '/api/v1/auth/csrf')
      return response({ headerName: 'X-CSRF-TOKEN', token: 'csrf-only' });
    return new Response(
      JSON.stringify({
        code: 'RATE_LIMITED',
        message: 'private details',
        requestId: 'test',
        timestamp: 0,
      }),
      {
        status: 429,
        headers: { 'Content-Type': 'application/json', 'Retry-After': '120' },
      },
    );
  };
  await assert.rejects(
    authApi.requestCode('+12025550123', 'SMS'),
    (failure) => {
      assert.equal(failure instanceof AuthError, true);
      assert.equal(typeof failure.retryAt, 'number');
      assert.ok(failure.retryAt >= before + 120000);
      assert.match(authMessage(failure), /2 minutes/);
      return true;
    },
  );
});

test('cooldown responses are distinguished from hourly quota failures', async () => {
  globalThis.fetch = async (url) => {
    if (url === '/api/v1/auth/csrf')
      return response({ headerName: 'X-CSRF-TOKEN', token: 'csrf-only' });
    return new Response(
      JSON.stringify({
        code: 'OTP_COOLDOWN',
        message: 'private details',
        requestId: 'test',
        timestamp: 0,
      }),
      {
        status: 429,
        headers: { 'Content-Type': 'application/json', 'Retry-After': '10' },
      },
    );
  };
  await assert.rejects(
    authApi.requestCode('+12025550123', 'SMS'),
    (failure) => {
      assert.match(authMessage(failure), /before requesting another code/);
      return true;
    },
  );
});

test('invalid OTP errors are safe and never trigger session renewal', async () => {
  const requests = [];
  globalThis.fetch = async (url) => {
    requests.push(url);
    if (url === '/api/v1/auth/csrf')
      return response({ headerName: 'X-CSRF-TOKEN', token: 'csrf-only' });
    return response(
      {
        code: 'INVALID_CODE',
        message: 'private OTP 123456',
        requestId: 'test',
        timestamp: 0,
      },
      401,
    );
  };
  await assert.rejects(
    authApi.verify(id, '000000'),
    (failure) =>
      failure instanceof AuthError && !failure.message.includes('123456'),
  );
  assert.equal(requests.includes('/api/v1/auth/refresh'), false);
});

test('concurrent expired-session requests share one renewal', async () => {
  let renewed = false;
  let renewals = 0;
  globalThis.fetch = async (url) => {
    if (url === '/api/v1/auth/csrf')
      return response({ headerName: 'X-CSRF-TOKEN', token: 'csrf-only' });
    if (url === '/api/v1/auth/refresh') {
      renewals++;
      renewed = true;
      return response(profile);
    }
    return renewed ? response(profile) : unauthorized();
  };
  const profiles = await Promise.all([authApi.current(), authApi.current()]);
  assert.deepEqual(profiles, [profile, profile]);
  assert.equal(renewals, 1);
});

test('anonymous sessions produce the login state after renewal is rejected', async () => {
  globalThis.fetch = async (url) =>
    url === '/api/v1/auth/csrf'
      ? response({ headerName: 'X-CSRF-TOKEN', token: 'csrf-only' })
      : unauthorized();
  assert.equal(await authApi.current(), null);
});

test('malformed account responses and network failures never become private UI errors', async () => {
  globalThis.fetch = async () => response({ unexpected: 'private value' });
  await assert.rejects(
    authApi.current(),
    (failure) =>
      failure instanceof AuthError && !failure.message.includes('private'),
  );
  globalThis.fetch = async () => {
    throw new Error('private network detail');
  };
  await assert.rejects(
    authApi.current(),
    (failure) =>
      failure instanceof AuthError && !failure.message.includes('private'),
  );
});

test('phone quota failures identify a number-specific block with a retry delay', async () => {
  globalThis.fetch = async (url) => {
    if (url === '/api/v1/auth/csrf')
      return response({ headerName: 'X-CSRF-TOKEN', token: 'csrf-only' });
    return new Response(
      JSON.stringify({
        code: 'PHONE_RATE_LIMITED',
        message: 'private details',
        requestId: 'test',
        timestamp: 0,
      }),
      {
        status: 429,
        headers: { 'Content-Type': 'application/json', 'Retry-After': '120' },
      },
    );
  };
  await assert.rejects(
    authApi.requestCode('+12025550123', 'SMS'),
    (failure) => {
      assert.equal(failure.phoneSpecific, true);
      assert.match(authMessage(failure), /this number/);
      assert.match(authMessage(failure), /2 minutes/);
      return true;
    },
  );
  assert.equal(new AuthError(429, 'OTP_COOLDOWN').phoneSpecific, true);
  assert.equal(new AuthError(429, 'RATE_LIMITED').phoneSpecific, false);
});
