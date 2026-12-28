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

export interface Profile {
  readonly id: string;
  readonly phone: string;
  readonly version: number;
}

export interface Challenge {
  readonly id: string;
  readonly expiresAt: number;
  readonly retryAt: number;
}

export interface SessionView {
  readonly id: string;
  readonly current: boolean;
  readonly createdAt: number;
  readonly lastUsedAt: number;
  readonly expiresAt: number;
}

export interface SessionPage {
  readonly items: readonly SessionView[];
  readonly page: number;
  readonly size: number;
  readonly total: number;
}

function object(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function uuid(value: unknown): value is string {
  return (
    typeof value === 'string' &&
    /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(
      value,
    )
  );
}

function integer(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value >= 0;
}

export function isProfile(value: unknown): value is Profile {
  return (
    object(value) &&
    uuid(value.id) &&
    typeof value.phone === 'string' &&
    /^\+[1-9][0-9]{7,14}$/.test(value.phone) &&
    integer(value.version)
  );
}

export function isChallenge(value: unknown): value is Challenge {
  return (
    object(value) &&
    uuid(value.id) &&
    integer(value.expiresAt) &&
    integer(value.retryAt)
  );
}

export function isSessionPage(value: unknown): value is SessionPage {
  return (
    object(value) &&
    integer(value.page) &&
    integer(value.size) &&
    value.size >= 1 &&
    value.size <= 100 &&
    integer(value.total) &&
    Array.isArray(value.items) &&
    value.items.length <= value.size &&
    value.items.length <= value.total &&
    value.items.every(
      (item: unknown) =>
        object(item) &&
        uuid(item.id) &&
        typeof item.current === 'boolean' &&
        integer(item.createdAt) &&
        integer(item.lastUsedAt) &&
        integer(item.expiresAt),
    )
  );
}

export interface BusinessEnrollment {
  readonly businessName: string;
  readonly propertyName: string;
  readonly registrationSlug: string;
  readonly timeZone: string;
  readonly ownerId: string;
}

export interface BusinessSummary {
  readonly id: string;
  readonly propertyId: string;
  readonly enrolledAt: number;
  readonly enrollment: BusinessEnrollment;
}
