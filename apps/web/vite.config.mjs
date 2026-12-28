import { fileURLToPath } from 'node:url';
import react from '@vitejs/plugin-react';
import { loadEnv } from 'vite';
import { defineConfig } from 'vitest/config';

export default defineConfig(({ mode }) => {
  const env = loadEnv(
    mode,
    fileURLToPath(new URL('../..', import.meta.url)),
    '',
  );
  const proxy = {
    '^/api/v1/platform/businesses(?:/|\\?|$)': {
      target: env.BUSINESS_URL || 'http://127.0.0.1:8081',
      changeOrigin: true,
    },
    '/api': {
      target: env.BACKEND_URL || 'http://127.0.0.1:8080',
      changeOrigin: true,
    },
  };

  return {
    plugins: [react()],
    server: { port: 5173, strictPort: true, proxy },
    preview: { port: 4173, strictPort: true, proxy },
    test: { environment: 'jsdom', restoreMocks: true },
  };
});
