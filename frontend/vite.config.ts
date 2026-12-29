import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

/** The Spring Boot application, started from its own folder. */
const backend = process.env.BACKEND_URL ?? 'http://localhost:8080';

/**
 * Same origin as the API for the browser, so no CORS rule is needed. The stylesheet and
 * the icons are those of the server-rendered pages. In Docker, nginx.conf does the same.
 */
const proxy = Object.fromEntries(['/api', '/css', '/icons.svg', '/favicon.svg'].map((path) => [path, backend]));

export default defineConfig({
  plugins: [react()],
  server: { port: 5174, strictPort: true, proxy },
  preview: { port: 5174, strictPort: true, proxy },
  // On a busy computer, a test stopped too early would go on typing in the next one
  test: { environment: 'jsdom', setupFiles: './src/test/setup.ts', testTimeout: 30_000 },
});
