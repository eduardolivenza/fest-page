import { defineConfig } from '@playwright/test';

/**
 * Phone-size checks of the built web and admin apps. The API is mocked in each test (page.route), so only the two
 * Next servers run. Build first: `pnpm --filter "./apps/*" run build`, then `pnpm e2e`.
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
    { command: 'pnpm --filter @festpage/web start', url: 'http://localhost:3000', reuseExistingServer: !process.env['CI'] },
    { command: 'pnpm --filter @festpage/admin start', url: 'http://localhost:3002', reuseExistingServer: !process.env['CI'] },
  ],
});
