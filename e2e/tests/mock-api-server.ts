import { createServer } from 'node:http';
import { apiAnswer } from './support';

/** Where the mock listens; playwright.config.ts gives it to the web app as API_INTERNAL_URL. */
export const MOCK_API_PORT = 3901;

/**
 * Global setup: the web app renders pages on the server (products in the HTML, for search engines), and those
 * server-side calls never go through the browser's `page.route`. They reach this server instead, which answers with
 * the same fixtures. Returns the teardown that stops it.
 */
export default async function startMockApi(): Promise<() => Promise<void>> {
  const server = createServer((req, res) => {
    const { status, body } = apiAnswer(req.method ?? 'GET', new URL(req.url ?? '/', `http://localhost:${MOCK_API_PORT}`));
    res.writeHead(status, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify(body));
  });
  await new Promise<void>((resolve) => server.listen(MOCK_API_PORT, '127.0.0.1', resolve));
  return () => new Promise<void>((resolve) => server.close(() => resolve()));
}
