import {
  isApiError,
  isChallenge,
  isProfile,
  isSessionPage,
} from '@algalyst/shared';
import type { Challenge, Profile, SessionPage } from '@algalyst/shared';

export type Channel = 'SMS' | 'WHATSAPP';

export class AuthError extends Error {
  readonly status: number;
  readonly code: string;
  readonly retryAt: number | null;
  readonly phoneSpecific: boolean;
  constructor(status: number, code: string, retryAt: number | null = null) {
    const messages: Record<string, string> = {
      INVALID_CODE: 'That code is invalid or has expired.',
      PHONE_RATE_LIMITED:
        'Too many attempts for this number. Please try again later.',
      OTP_COOLDOWN: 'Please wait before requesting another code.',
      RATE_LIMITED: 'Too many attempts. Please try again later.',
      DELIVERY_UNAVAILABLE: 'We couldn’t send a code. Please try again later.',
      AUTH_REQUIRED: 'Please sign in to continue.',
      RECENT_LOGIN_REQUIRED: 'Sign in again before changing your phone number.',
      PHONE_CHANGE_CONFLICT: 'That phone change could not be completed.',
      VALIDATION_ERROR: 'Check the details and try again.',
    };
    super(
      messages[code] ?? 'We couldn’t complete that request. Please try again.',
    );
    this.status = status;
    this.code = code;
    this.retryAt = retryAt;
    this.phoneSpecific =
      code === 'OTP_COOLDOWN' || code === 'PHONE_RATE_LIMITED';
  }
}

let csrfPending: Promise<string> | undefined;
let refreshPending: Promise<void> | undefined;

async function error(response: Response): Promise<AuthError> {
  const header = response.headers.get('Retry-After');
  const seconds = header !== null && /^\d+$/.test(header) ? Number(header) : 0;
  const retryAt =
    response.status === 429 &&
    Number.isSafeInteger(seconds) &&
    seconds > 0 &&
    seconds <= 86400
      ? Date.now() + seconds * 1000
      : null;
  try {
    const body: unknown = await response.json();
    if (isApiError(body))
      return new AuthError(response.status, body.code, retryAt);
  } catch {
    /* Only fixed public messages are exposed. */
  }
  return new AuthError(
    response.status,
    response.status === 401 ? 'AUTH_REQUIRED' : 'REQUEST_FAILED',
  );
}

async function csrf(): Promise<string> {
  if (!csrfPending) {
    csrfPending = (async () => {
      const response = await fetch('/api/v1/auth/csrf', {
        credentials: 'same-origin',
        cache: 'no-store',
        signal: AbortSignal.timeout(10000),
      });
      if (!response.ok) throw await error(response);
      const body: unknown = await response.json();
      if (
        typeof body !== 'object' ||
        body === null ||
        !('token' in body) ||
        typeof body.token !== 'string' ||
        body.token.length < 1 ||
        body.token.length > 512 ||
        !('headerName' in body) ||
        body.headerName !== 'X-CSRF-TOKEN'
      ) {
        throw new AuthError(500, 'INVALID_RESPONSE');
      }
      return body.token;
    })()
      .catch((failure: unknown) => {
        if (failure instanceof AuthError) throw failure;
        throw new AuthError(0, 'NETWORK_ERROR');
      })
      .finally(() => {
        csrfPending = undefined;
      });
  }
  return csrfPending;
}

async function raw(
  path: string,
  method: string,
  body?: unknown,
  signal?: AbortSignal,
): Promise<Response> {
  const headers: Record<string, string> = {};
  if (method !== 'GET') headers['X-CSRF-TOKEN'] = await csrf();
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  try {
    return await fetch(`/api/v1${path}`, {
      method,
      headers,
      credentials: 'same-origin',
      cache: 'no-store',
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
      signal: signal
        ? AbortSignal.any([signal, AbortSignal.timeout(10000)])
        : AbortSignal.timeout(10000),
    });
  } catch (failure) {
    if (failure instanceof DOMException && failure.name === 'AbortError')
      throw failure;
    throw new AuthError(0, 'NETWORK_ERROR');
  }
}

async function renew(): Promise<void> {
  if (!refreshPending) {
    const perform = async () => {
      // Another tab may have renewed while this tab waited for the shared browser lock.
      const current = await raw('/me', 'GET');
      if (current.ok) return;
      const currentError = await error(current);
      if (current.status !== 401 || currentError.code !== 'AUTH_REQUIRED')
        throw currentError;
      const refreshed = await raw('/auth/refresh', 'POST');
      if (!refreshed.ok) throw await error(refreshed);
    };
    refreshPending = (
      typeof navigator !== 'undefined' && navigator.locks
        ? navigator.locks.request('algalyst-session-renewal', perform)
        : perform()
    ).finally(() => {
      refreshPending = undefined;
    });
  }
  return refreshPending;
}

async function request(
  path: string,
  method: string,
  body?: unknown,
  signal?: AbortSignal,
  renewable = true,
): Promise<Response> {
  let response = await raw(path, method, body, signal);
  if (!response.ok) {
    const failure = await error(response);
    if (
      renewable &&
      failure.status === 401 &&
      failure.code === 'AUTH_REQUIRED'
    ) {
      await renew();
      response = await raw(path, method, body, signal);
    } else throw failure;
  }
  if (!response.ok) throw await error(response);
  return response;
}

async function decode<T>(
  response: Response,
  valid: (value: unknown) => value is T,
): Promise<T> {
  let body: unknown;
  try {
    body = await response.json();
  } catch {
    throw new AuthError(500, 'INVALID_RESPONSE');
  }
  if (!valid(body)) throw new AuthError(500, 'INVALID_RESPONSE');
  return body;
}

export const authApi = {
  async current(signal?: AbortSignal): Promise<Profile | null> {
    try {
      return await decode(
        await request('/me', 'GET', undefined, signal),
        isProfile,
      );
    } catch (failure) {
      if (failure instanceof AuthError && failure.status === 401) return null;
      throw failure;
    }
  },
  async requestCode(
    phone: string,
    channel: Channel,
    changing = false,
  ): Promise<Challenge> {
    return decode(
      await request(
        changing ? '/me/phone/request' : '/auth/request',
        'POST',
        { phone, channel },
        undefined,
        changing,
      ),
      isChallenge,
    );
  },
  async verify(
    challengeId: string,
    code: string,
    changing = false,
  ): Promise<Profile> {
    return decode(
      await request(
        changing ? '/me/phone/verify' : '/auth/verify',
        'POST',
        { challengeId, code },
        undefined,
        changing,
      ),
      isProfile,
    );
  },
  async logout(): Promise<void> {
    await request('/auth/logout', 'POST');
  },
  async sessions(page = 0, signal?: AbortSignal): Promise<SessionPage> {
    return decode(
      await request(
        `/me/sessions?page=${page}&size=20`,
        'GET',
        undefined,
        signal,
      ),
      isSessionPage,
    );
  },
  async revoke(id: string): Promise<void> {
    await request(`/me/sessions/${encodeURIComponent(id)}`, 'DELETE');
  },
};

export function authMessage(failure: unknown): string {
  if (failure instanceof AuthError && failure.retryAt !== null) {
    const seconds = Math.max(
      1,
      Math.ceil((failure.retryAt - Date.now()) / 1000),
    );
    const minutes = Math.ceil(seconds / 60);
    const wait =
      seconds >= 60
        ? `${minutes} ${minutes === 1 ? 'minute' : 'minutes'}`
        : `${seconds} ${seconds === 1 ? 'second' : 'seconds'}`;
    if (failure.code === 'OTP_COOLDOWN')
      return `Please wait ${wait} before requesting another code.`;
    if (failure.code === 'PHONE_RATE_LIMITED')
      return `Too many attempts for this number. Try again in ${wait}.`;
    if (failure.code === 'RATE_LIMITED')
      return `Too many attempts. Try again in ${wait}.`;
  }
  return failure instanceof AuthError
    ? failure.message
    : 'We couldn’t complete that request. Please try again.';
}
