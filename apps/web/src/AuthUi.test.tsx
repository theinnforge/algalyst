import { act } from 'react';
import { createRoot } from 'react-dom/client';
import type { Root } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { App } from './App';
import { authApi, AuthError } from './api/auth';

vi.mock('./api/auth', async (original) => {
  const actual = await original<typeof import('./api/auth')>();
  return {
    ...actual,
    authApi: {
      current: vi.fn(),
      requestCode: vi.fn(),
      verify: vi.fn(),
      sessions: vi.fn(),
      revoke: vi.fn(),
      logout: vi.fn(),
    },
  };
});
const id = '12345678-1234-4234-8234-123456789012';
const profile = { id, phone: '+12025550123', version: 0 };
let container: HTMLDivElement;
let root: Root;

beforeEach(() => {
  Object.assign(globalThis, { IS_REACT_ACT_ENVIRONMENT: true });
  vi.resetAllMocks();
  vi.stubGlobal(
    'fetch',
    vi.fn().mockResolvedValue(new Response('{"status":"UP"}')),
  );
  vi.mocked(authApi.current).mockResolvedValue(null);
  vi.mocked(authApi.sessions).mockResolvedValue({
    items: [],
    page: 0,
    size: 20,
    total: 0,
  });
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);
});
afterEach(async () => {
  await act(async () => root.unmount());
  container.remove();
  vi.unstubAllGlobals();
  vi.useRealTimers();
});

async function input(selector: string, value: string) {
  const element = container.querySelector<HTMLInputElement>(selector);
  if (!element) throw new Error('Input not found');
  await act(async () => {
    Object.getOwnPropertyDescriptor(
      HTMLInputElement.prototype,
      'value',
    )?.set?.call(element, value);
    element.dispatchEvent(new Event('input', { bubbles: true }));
  });
}
async function submit() {
  await act(async () => {
    container
      .querySelector('form')
      ?.dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
  });
}

it('requests SMS by default, verifies a code, and displays account security', async () => {
  vi.mocked(authApi.requestCode).mockResolvedValue({
    id,
    expiresAt: Date.now() + 300000,
    retryAt: Date.now() + 60000,
  });
  vi.mocked(authApi.verify).mockResolvedValue(profile);
  await act(async () => root.render(<App />));
  await input('#phone', '+12025550123');
  await submit();
  expect(authApi.requestCode).toHaveBeenCalledWith(
    '+12025550123',
    'SMS',
    false,
  );
  expect(container.textContent).toContain('Resend in');
  await input('#code', '123456');
  await submit();
  expect(authApi.verify).toHaveBeenCalledWith(id, '123456', false);
  expect(container.textContent).toContain('You’re signed in.');
  expect(container.textContent).toContain('Signed-in sessions');
});

it('uses WhatsApp only after an explicit choice', async () => {
  vi.mocked(authApi.requestCode).mockResolvedValue({
    id,
    expiresAt: Date.now() + 300000,
    retryAt: Date.now() + 60000,
  });
  await act(async () => root.render(<App />));
  await input('#phone', '+12025550123');
  const button = Array.from(container.querySelectorAll('button')).find(
    (item) => item.textContent === 'Use WhatsApp instead',
  );
  await act(async () => button?.click());
  expect(authApi.requestCode).toHaveBeenCalledWith(
    '+12025550123',
    'WHATSAPP',
    false,
  );
});

it('shows fixed safe errors and allows an invalid code to be corrected', async () => {
  vi.mocked(authApi.requestCode).mockResolvedValue({
    id,
    expiresAt: Date.now() + 300000,
    retryAt: Date.now() + 60000,
  });
  vi.mocked(authApi.verify)
    .mockRejectedValueOnce(new AuthError(401, 'INVALID_CODE'))
    .mockResolvedValue(profile);
  await act(async () => root.render(<App />));
  await input('#phone', '+12025550123');
  await submit();
  await input('#code', '000000');
  await submit();
  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'invalid or has expired',
  );
  await input('#code', '123456');
  await submit();
  expect(container.textContent).toContain('You’re signed in.');
});

it('revokes another session and logs out the current browser', async () => {
  vi.mocked(authApi.current).mockResolvedValue(profile);
  vi.mocked(authApi.sessions).mockResolvedValue({
    items: [{ id, current: false, createdAt: 1, lastUsedAt: 2, expiresAt: 3 }],
    page: 0,
    size: 20,
    total: 1,
  });
  vi.mocked(authApi.revoke).mockResolvedValue(undefined);
  vi.mocked(authApi.logout).mockResolvedValue(undefined);
  await act(async () => root.render(<App />));
  const revoke = Array.from(container.querySelectorAll('button')).find(
    (item) => item.textContent === 'Sign out session',
  );
  await act(async () => revoke?.click());
  expect(authApi.revoke).toHaveBeenCalledWith(id);
  await act(async () =>
    container
      .querySelector('header button')
      ?.dispatchEvent(new MouseEvent('click', { bubbles: true })),
  );
  expect(authApi.logout).toHaveBeenCalled();
  expect(container.textContent).toContain('Welcome to Algalyst.');
});

it('verifies a new phone while preserving the account', async () => {
  vi.mocked(authApi.current).mockResolvedValue(profile);
  vi.mocked(authApi.requestCode).mockResolvedValue({
    id,
    expiresAt: Date.now() + 300000,
    retryAt: Date.now() + 60000,
  });
  vi.mocked(authApi.verify).mockResolvedValue({
    ...profile,
    phone: '+12025550124',
    version: 1,
  });
  await act(async () => root.render(<App />));
  const change = Array.from(container.querySelectorAll('button')).find(
    (item) => item.textContent === 'Change phone number',
  );
  await act(async () => change?.click());
  await input('#new-phone', '+12025550124');
  await submit();
  await input('#new-phone-code', '123456');
  await submit();
  expect(authApi.verify).toHaveBeenCalledWith(id, '123456', true);
  expect(container.textContent).toContain('+12025550124');
});

it('counts down an initial rate limit and enables another request when it expires', async () => {
  vi.useFakeTimers();
  vi.mocked(authApi.requestCode).mockRejectedValue(
    new AuthError(429, 'RATE_LIMITED', Date.now() + 120000),
  );
  await act(async () => root.render(<App />));
  await input('#phone', '+12025550123');
  await submit();
  expect(container.textContent).toContain('Try again in 2 minutes');
  expect(
    container.querySelector<HTMLButtonElement>('button[type="submit"]')
      ?.disabled,
  ).toBe(true);
  const whatsApp = Array.from(container.querySelectorAll('button')).find(
    (item) => item.textContent === 'Use WhatsApp instead',
  );
  expect(whatsApp?.disabled).toBe(true);
  await input('#phone', '+12025550124');
  expect(
    container.querySelector<HTMLButtonElement>('button[type="submit"]')
      ?.disabled,
  ).toBe(true);
  await submit();
  expect(authApi.requestCode).toHaveBeenCalledTimes(1);
  await act(async () => {
    vi.advanceTimersByTime(120000);
  });
  expect(
    container.querySelector<HTMLButtonElement>('button[type="submit"]')
      ?.disabled,
  ).toBe(false);
  expect(container.querySelector('[role="alert"]')).toBeNull();
});

it('keeps verification available when a resend hits the hourly cap', async () => {
  vi.useFakeTimers();
  vi.mocked(authApi.requestCode)
    .mockResolvedValueOnce({
      id,
      expiresAt: Date.now() + 300000,
      retryAt: Date.now() + 60000,
    })
    .mockRejectedValueOnce(
      new AuthError(429, 'RATE_LIMITED', Date.now() + 120000),
    );
  vi.mocked(authApi.verify).mockResolvedValue(profile);
  await act(async () => root.render(<App />));
  await input('#phone', '+12025550123');
  await submit();
  await act(async () => {
    vi.advanceTimersByTime(60000);
  });
  const resend = Array.from(container.querySelectorAll('button')).find(
    (item) => item.textContent === 'Resend SMS',
  );
  await act(async () => resend?.click());
  expect(authApi.requestCode).toHaveBeenCalledTimes(2);
  expect(
    container.querySelector<HTMLButtonElement>('button[type="submit"]')
      ?.disabled,
  ).toBe(false);
  await input('#code', '123456');
  await submit();
  expect(authApi.verify).toHaveBeenCalledWith(id, '123456', false);
  expect(container.textContent).toContain('You’re signed in.');
});

it.each(['OTP_COOLDOWN', 'PHONE_RATE_LIMITED'])(
  'allows another number during %s but keeps the original number blocked',
  async (code) => {
    vi.useFakeTimers();
    vi.mocked(authApi.requestCode)
      .mockRejectedValueOnce(new AuthError(429, code, Date.now() + 120000))
      .mockResolvedValueOnce({
        id,
        expiresAt: Date.now() + 300000,
        retryAt: Date.now() + 60000,
      });
    await act(async () => root.render(<App />));
    await input('#phone', '+12025550123');
    await submit();
    expect(
      container.querySelector<HTMLButtonElement>('button[type="submit"]')
        ?.disabled,
    ).toBe(true);
    await input('#phone', '+12025550124');
    expect(
      container.querySelector<HTMLButtonElement>('button[type="submit"]')
        ?.disabled,
    ).toBe(false);
    expect(container.querySelector('[role="alert"]')).toBeNull();
    await input('#phone', '+12025550123');
    expect(
      container.querySelector<HTMLButtonElement>('button[type="submit"]')
        ?.disabled,
    ).toBe(true);
    await input('#phone', '+12025550124');
    await submit();
    expect(authApi.requestCode).toHaveBeenCalledTimes(2);
    expect(authApi.requestCode).toHaveBeenLastCalledWith(
      '+12025550124',
      'SMS',
      false,
    );
    expect(container.querySelector('#code')).not.toBeNull();
  },
);

it('allows a different number during the resend cooldown of a delivered code', async () => {
  vi.useFakeTimers();
  vi.mocked(authApi.requestCode).mockResolvedValue({
    id,
    expiresAt: Date.now() + 300000,
    retryAt: Date.now() + 60000,
  });
  await act(async () => root.render(<App />));
  await input('#phone', '+12025550123');
  await submit();
  const different = Array.from(container.querySelectorAll('button')).find(
    (item) => item.textContent === 'Use a different number',
  );
  await act(async () => different?.click());
  expect(
    container.querySelector<HTMLButtonElement>('button[type="submit"]')
      ?.disabled,
  ).toBe(true);
  await input('#phone', '+12025550124');
  expect(
    container.querySelector<HTMLButtonElement>('button[type="submit"]')
      ?.disabled,
  ).toBe(false);
  await submit();
  expect(authApi.requestCode).toHaveBeenLastCalledWith(
    '+12025550124',
    'SMS',
    false,
  );
});
