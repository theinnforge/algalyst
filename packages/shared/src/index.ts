export interface HealthResponse {
  readonly status: 'UP';
}

export function isHealthResponse(value: unknown): value is HealthResponse {
  return (
    typeof value === 'object' &&
    value !== null &&
    'status' in value &&
    value.status === 'UP'
  );
}
