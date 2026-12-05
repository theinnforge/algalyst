import { isHealthResponse } from '@algalyst/shared';
import type { HealthResponse } from '@algalyst/shared';

export async function getHealth(signal: AbortSignal): Promise<HealthResponse> {
  const response = await fetch('/api/v1/health', {
    signal: AbortSignal.any([signal, AbortSignal.timeout(5000)]),
    headers: { Accept: 'application/json' },
    cache: 'no-store',
  });
  if (!response.ok) {
    throw new Error('The service is unavailable.');
  }
  const body: unknown = await response.json();
  if (!isHealthResponse(body)) {
    throw new Error('The service returned an unexpected response.');
  }
  return body;
}
