import { defineConfig } from '@playwright/test';
import { MOCK_API_PORT } from './tests/mock-api-server';

/**
 * Phone-size checks of the built web and admin apps. The API is mocked: in the browser by each test (page.route), and
 * for the web app's server-side rendering by a small mock server (tests/mock-api-server.ts, the global setup).
 * Build first: `pnpm --filter "./apps/*" run build`, then `pnpm e2e`.
 *
 * Uses the installed Google Chrome (`channel: 'chrome'`): GitHub's ubuntu runners have it, so CI downloads no browser.
 */
const PHONE = {
  channel: 'chrome',
  // A small, common Android width; anything that fits here fits on bigger phones.
  viewport: { width: 360, height: 780 },
  deviceScaleFactor: 2,
  isMobile: true,
  hasTouch: true,
};

export default defineConfig({
  testDir: './tests',
  globalSetup: './tests/mock-api-server.ts',
  fullyParallel: true,
  forbidOnly: Boolean(process.env['CI']),
  retries: process.env['CI'] ? 1 : 0,
  reporter: process.env['CI'] ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: { trace: 'retain-on-failure', screenshot: 'only-on-failure' },
  projects: [
    { name: 'web-phone', testMatch: /web\..*\.spec\.ts/, use: { ...PHONE, baseURL: 'http://localhost:3000' } },
    { name: 'admin-phone', testMatch: /admin\..*\.spec\.ts/, use: { ...PHONE, baseURL: 'http://localhost:3002' } },
  ],
  webServer: [
    {
      command: 'pnpm --filter @festpage/web start',
      url: 'http://localhost:3000',
      reuseExistingServer: !process.env['CI'],
      env: { API_INTERNAL_URL: `http://127.0.0.1:${MOCK_API_PORT}` },
    },
    { command: 'pnpm --filter @festpage/admin start', url: 'http://localhost:3002', reuseExistingServer: !process.env['CI'] },
  ],
});
