/**
 * FestPage mail Worker: the api (K3s, no SMTP) asks it to email a contact form message to the recipients
 * listed in the admin, through Cloudflare Email Service's `send_email` binding.
 *
 *   POST /send   Authorization: Bearer <API_TOKEN>
 *   { "to": ["a@x.com"], "replyTo": "visitor@y.com", "subject": "...", "text": "..." }
 *   200 { sent: [...], failed: [] } | 502 { sent: [...], failed: [{ to, code }] } | 400 | 401 | 404 | 405
 *
 * One email per recipient: on the Workers Free plan Cloudflare only delivers to verified destination
 * addresses, so an unverified one must not block the others (and nobody sees the other recipients).
 */

/** The parts of Cloudflare's `send_email` binding (structured API) this Worker uses. */
export interface EmailBinding {
  send(message: {
    from: string;
    to: string;
    subject: string;
    text: string;
    replyTo?: string;
  }): Promise<{ messageId: string }>;
}

export interface Env {
  EMAIL: EmailBinding;
  MAIL_FROM: string;
  API_TOKEN?: string;
}

export interface SendRequest {
  to: string[];
  replyTo?: string;
  subject: string;
  text: string;
}

const MAX_RECIPIENTS = 50;
const MAX_SUBJECT = 998; // RFC 5322 line limit, also Cloudflare's
const MAX_TEXT = 100_000;
const EMAIL = /^[^@\s]+@[^@\s]+\.[^@\s]+$/; // same rule as the api's Validation.EMAIL

const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    if (url.pathname !== '/send') return json(404, { message: 'Not found' });
    if (request.method !== 'POST') return json(405, { message: 'Method not allowed' });
    if (!(await authorized(request, env))) return json(401, { message: 'Unauthorized' });

    let body: unknown;
    try {
      body = await request.json();
    } catch {
      return json(400, { message: 'Invalid JSON' });
    }
    const message = parse(body);
    if (typeof message === 'string') return json(400, { message });

    const sent: string[] = [];
    const failed: { to: string; code: string }[] = [];
    for (const to of message.to) {
      try {
        await env.EMAIL.send({
          from: env.MAIL_FROM,
          to,
          subject: message.subject,
          text: message.text,
          ...(message.replyTo ? { replyTo: message.replyTo } : {}),
        });
        sent.push(to);
      } catch (e) {
        // e.g. E_RECIPIENT_NOT_ALLOWED: the address is not verified in Email Routing.
        const code = (e as { code?: unknown })?.code;
        failed.push({ to, code: typeof code === 'string' ? code : 'E_SEND_FAILED' });
      }
    }
    return json(failed.length === 0 ? 200 : 502, { sent, failed });
  },
};

/** Fails closed when API_TOKEN is not set. Compares SHA-256 digests in constant time (no length leak). */
async function authorized(request: Request, env: Env): Promise<boolean> {
  const expected = env.API_TOKEN ?? '';
  const header = request.headers.get('Authorization') ?? '';
  if (expected.length < 32 || !header.startsWith('Bearer ')) return false;
  const [a, b] = await Promise.all([digest(header.slice('Bearer '.length)), digest(expected)]);
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a[i]! ^ b[i]!;
  return diff === 0;
}

async function digest(value: string): Promise<Uint8Array> {
  return new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(value)));
}

/** @returns the request, or an error message */
export function parse(body: unknown): SendRequest | string {
  if (typeof body !== 'object' || body === null) return 'Body must be a JSON object';
  const { to, replyTo, subject, text } = body as Record<string, unknown>;
  if (!Array.isArray(to) || to.length === 0 || to.length > MAX_RECIPIENTS) {
    return `to must be a list of 1 to ${MAX_RECIPIENTS} addresses`;
  }
  if (!to.every((t) => typeof t === 'string' && EMAIL.test(t))) return 'to contains an invalid address';
  if (replyTo !== undefined && replyTo !== null && (typeof replyTo !== 'string' || !EMAIL.test(replyTo))) {
    return 'replyTo is not a valid address';
  }
  if (typeof subject !== 'string' || subject.trim() === '' || subject.length > MAX_SUBJECT || /[\r\n]/.test(subject)) {
    return `subject must be one line of at most ${MAX_SUBJECT} characters`;
  }
  if (typeof text !== 'string' || text.trim() === '' || text.length > MAX_TEXT) {
    return `text must be 1 to ${MAX_TEXT} characters`;
  }
  return { to: [...new Set(to as string[])], ...(typeof replyTo === 'string' ? { replyTo } : {}), subject, text };
}
