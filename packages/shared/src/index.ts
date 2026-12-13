export interface HealthResponse {
  readonly status: 'UP';
}

export interface ApiError {
  readonly code: string;
  readonly message: string;
  readonly requestId: string;
  readonly timestamp: number;
}

export interface PageResult<T> {
  readonly items: readonly T[];
  readonly page: number;
  readonly size: number;
  readonly total: number;
}

export function isApiError(value: unknown): value is ApiError {
  return (
    typeof value === 'object' &&
    value !== null &&
    'code' in value &&
    typeof value.code === 'string' &&
    value.code.length > 0 &&
    'message' in value &&
    typeof value.message === 'string' &&
    'requestId' in value &&
    typeof value.requestId === 'string' &&
    /^[A-Za-z0-9._-]{1,64}$/.test(value.requestId) &&
    'timestamp' in value &&
    typeof value.timestamp === 'number' &&
    Number.isSafeInteger(value.timestamp) &&
    value.timestamp >= 0
  );
}

export function isHealthResponse(value: unknown): value is HealthResponse {
  return (
    typeof value === 'object' &&
    value !== null &&
    'status' in value &&
    value.status === 'UP'
  );
}
