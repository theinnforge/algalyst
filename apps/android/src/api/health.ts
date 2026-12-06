import { isHealthResponse } from '@algalyst/shared';
import type { HealthResponse } from '@algalyst/shared';

export async function getHealth(
  apiUrl: string,
  signal: AbortSignal,
  request: typeof fetch = fetch,
  timeoutMs = 5000,
): Promise<HealthResponse> {
  // Use APIs available on native Hermes as well as Node; do not require
  // browser-only AbortSignal.any/timeout implementations.
  const controller = new AbortController();
  const abort = () => controller.abort();
  signal.addEventListener('abort', abort, { once: true });
  if (signal.aborted) controller.abort();
  const timeout = setTimeout(abort, timeoutMs);
  try {
    const response = await request(`${apiUrl}/api/v1/health`, {
      signal: controller.signal,
      headers: { Accept: 'application/json' },
    });
    if (!response.ok) throw new Error('HTTP failure');
    const body: unknown = await response.json();
    if (!isHealthResponse(body)) throw new Error('Invalid health response');
    return body;
  } catch {
    throw new Error('Unable to connect. Please try again.');
  } finally {
    clearTimeout(timeout);
    signal.removeEventListener('abort', abort);
  }
}
