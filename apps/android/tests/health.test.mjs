import assert from 'node:assert/strict';
import { test } from 'node:test';
import { getHealth } from '../src/api/health.ts';

test('requests the versioned endpoint and validates the shared public contract', async () => {
  let requested = false;
  const request = async (url, options) => {
    requested = true;
    assert.equal(url, 'http://127.0.0.1:8080/api/v1/health');
    assert.equal(options.headers.Accept, 'application/json');
    assert.equal(options.signal.aborted, false);
    return new Response('{"status":"UP"}');
  };
  assert.deepEqual(
    await getHealth(
      'http://127.0.0.1:8080',
      new AbortController().signal,
      request,
    ),
    { status: 'UP' },
  );
  assert.equal(requested, true);
});

test('HTTP, malformed data and network errors are safe; a later request can recover', async () => {
  for (const request of [
    async () => new Response('private details', { status: 503 }),
    async () => new Response('{"status":"DOWN"}'),
    async () => new Response('private details'),
    async () => {
      throw new Error('private details');
    },
  ]) {
    await assert.rejects(
      getHealth('http://127.0.0.1:8080', new AbortController().signal, request),
      { message: 'Unable to connect. Please try again.' },
    );
  }
  assert.deepEqual(
    await getHealth(
      'http://127.0.0.1:8080',
      new AbortController().signal,
      async () => new Response('{"status":"UP"}'),
    ),
    { status: 'UP' },
  );
});

const waitUntilAborted = async (_url, { signal }) =>
  new Promise((_resolve, reject) => {
    if (signal.aborted) reject(new Error('aborted'));
    signal.addEventListener('abort', () => reject(new Error('aborted')), {
      once: true,
    });
  });

test('cancels in-flight requests and bounds network waits', async () => {
  const controller = new AbortController();
  const pending = getHealth(
    'http://127.0.0.1:8080',
    controller.signal,
    waitUntilAborted,
  );
  controller.abort();
  await assert.rejects(pending);
  await assert.rejects(
    getHealth(
      'http://127.0.0.1:8080',
      new AbortController().signal,
      waitUntilAborted,
      10,
    ),
  );
});
