import { act } from 'react';
import { createRoot } from 'react-dom/client';
import type { Root } from 'react-dom/client';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ConnectionStatus as App } from './ConnectionStatus';

const failures: [string, () => Promise<Response>][] = [
  [
    'HTTP failure',
    () => Promise.resolve(new Response('private details', { status: 503 })),
  ],
  ['invalid body', () => Promise.resolve(new Response('{"status":"DOWN"}'))],
  ['invalid JSON', () => Promise.resolve(new Response('private details'))],
  ['network failure', () => Promise.reject(new Error('private details'))],
];

describe('application connectivity', () => {
  let container: HTMLDivElement;
  let root: Root;
  const fetchMock = vi.fn<typeof fetch>();

  beforeEach(() => {
    Object.assign(globalThis, { IS_REACT_ACT_ENVIRONMENT: true });
    vi.stubGlobal('fetch', fetchMock);
    fetchMock.mockReset();
    container = document.createElement('div');
    document.body.append(container);
    root = createRoot(container);
  });

  afterEach(async () => {
    await act(async () => root.unmount());
    container.remove();
    vi.unstubAllGlobals();
  });

  it('announces loading while the health request is pending', async () => {
    fetchMock.mockImplementation(() => new Promise(() => {}));
    await act(async () => root.render(<App />));
    expect(container.querySelector('output')?.textContent).toContain(
      'Connecting to Algalyst',
    );
  });

  it('connects through the versioned API', async () => {
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ status: 'UP' })));
    await act(async () => root.render(<App />));
    expect(container.textContent).toContain('Connected to Algalyst.');
    expect(fetchMock).toHaveBeenCalledWith(
      '/api/v1/health',
      expect.objectContaining({ signal: expect.any(AbortSignal) }),
    );
  });

  it.each(failures)(
    'shows a safe retry state after %s',
    async (_name, response) => {
      fetchMock.mockImplementation(response);
      await act(async () => root.render(<App />));
      expect(container.textContent).toContain('Unable to connect.');
      expect(container.textContent).not.toContain('private details');

      fetchMock.mockResolvedValue(new Response('{"status":"UP"}'));
      await act(async () => container.querySelector('button')?.click());
      expect(container.textContent).toContain('Connected to Algalyst.');
    },
  );

  it('cancels the health request when the application unmounts', async () => {
    const signals: AbortSignal[] = [];
    fetchMock.mockImplementation((_url, options) => {
      if (options?.signal) signals.push(options.signal);
      return new Promise(() => {});
    });
    await act(async () => root.render(<App />));
    expect(signals).toHaveLength(1);
    expect(signals[0]?.aborted).toBe(false);
    await act(async () => root.render(null));
    expect(signals[0]?.aborted).toBe(true);
  });
});
