import assert from 'node:assert/strict';

const base = process.env.WEB_URL || 'http://127.0.0.1:5173';
const page = await fetch(base, { signal: AbortSignal.timeout(10000) });
assert.equal(page.status, 200, 'Vite must serve the application');
assert.match(await page.text(), /<title>Algalyst<\/title>/);
const health = await fetch(new URL('/api/v1/health', base), {
  signal: AbortSignal.timeout(10000),
});
assert.equal(health.status, 200, 'Vite must proxy to the real backend');
assert.deepEqual(await health.json(), { status: 'UP' });
console.log('Web entry point and Vite → backend health smoke passed.');
