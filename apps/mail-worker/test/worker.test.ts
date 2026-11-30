import { describe, expect, it, vi } from 'vitest';
import worker, { type Env } from '../src/index';

const TOKEN = 'test-token-0123456789abcdef0123456789';

type Send = (message: { to: string }) => Promise<{ messageId: string }>;

function env(
  send = vi.fn<Send>(async () => ({ messageId: 'm-1' })),
  token: string | undefined = TOKEN,
): Env & { EMAIL: { send: typeof send } } {
  return { EMAIL: { send }, MAIL_FROM: 'web@festdescans.com', ...(token === undefined ? {} : { API_TOKEN: token }) };
}

const valid = {
  to: ['botiga@festdescans.com', 'pere@festdescans.com'],
  replyTo: 'maria@example.com',
  subject: 'Nuevo mensaje de contacto de Maria',
  text: 'Hola!\nVoldria informació.',
};

function post(body: unknown, init: { token?: string; path?: string; method?: string } = {}) {
  return new Request(`https://mailer.festdescans.com${init.path ?? '/send'}`, {
    method: init.method ?? 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(init.token === '' ? {} : { Authorization: `Bearer ${init.token ?? TOKEN}` }),
    },
    ...(init.method === 'GET' ? {} : { body: typeof body === 'string' ? body : JSON.stringify(body) }),
  });
}

describe('mail worker', () => {
  it('sends one email per recipient, from MAIL_FROM with the visitor as Reply-To', async () => {
    const e = env();

    const res = await worker.fetch(post(valid), e);

    expect(res.status).toBe(200);
    expect(await res.json()).toEqual({ sent: valid.to, failed: [] });
    expect(e.EMAIL.send).toHaveBeenCalledTimes(2);
    expect(e.EMAIL.send).toHaveBeenNthCalledWith(1, {
      from: 'web@festdescans.com',
      to: 'botiga@festdescans.com',
      subject: valid.subject,
      text: valid.text,
      replyTo: 'maria@example.com',
    });
    expect(e.EMAIL.send).toHaveBeenNthCalledWith(2, expect.objectContaining({ to: 'pere@festdescans.com' }));
  });

  it('keeps sending to the others when one recipient is rejected, and reports it with 502', async () => {
    const send = vi.fn<Send>(async (m) => {
      if (m.to === 'botiga@festdescans.com') throw Object.assign(new Error('not verified'), { code: 'E_RECIPIENT_NOT_ALLOWED' });
      return { messageId: 'm-2' };
    });

    const res = await worker.fetch(post(valid), env(send));

    expect(res.status).toBe(502);
    expect(await res.json()).toEqual({
      sent: ['pere@festdescans.com'],
      failed: [{ to: 'botiga@festdescans.com', code: 'E_RECIPIENT_NOT_ALLOWED' }],
    });
  });

  it('sends each address once and works without Reply-To', async () => {
    const e = env();

    await worker.fetch(post({ ...valid, replyTo: undefined, to: ['a@festdescans.com', 'a@festdescans.com'] }), e);

    expect(e.EMAIL.send).toHaveBeenCalledTimes(1);
    expect(e.EMAIL.send.mock.calls[0]![0]).not.toHaveProperty('replyTo');
  });

  it.each([
    ['no token', { token: '' }],
    ['a wrong token', { token: 'wrong-token-0123456789abcdef0123456789' }],
    ['a prefix of the token', { token: TOKEN.slice(0, -1) }],
  ])('rejects %s with 401', async (_, init) => {
    const e = env();

    const res = await worker.fetch(post(valid, init), e);

    expect(res.status).toBe(401);
    expect(e.EMAIL.send).not.toHaveBeenCalled();
  });

  it('fails closed when API_TOKEN is missing or too short', async () => {
    for (const token of [undefined, '', 'short']) {
      const e = env(undefined, token);
      expect((await worker.fetch(post(valid, { token: token || 'x' }), e)).status).toBe(401);
      expect(e.EMAIL.send).not.toHaveBeenCalled();
    }
  });

  it.each([
    ['not JSON', '{oops'],
    ['no recipients', { ...valid, to: [] }],
    ['an invalid recipient', { ...valid, to: ['nope'] }],
    ['too many recipients', { ...valid, to: Array.from({ length: 51 }, (_, i) => `u${i}@festdescans.com`) }],
    ['an invalid reply-to', { ...valid, replyTo: 'nope' }],
    ['a subject with a line break', { ...valid, subject: 'Hola\r\nBcc: victim@example.com' }],
    ['an empty text', { ...valid, text: ' ' }],
  ])('rejects %s with 400', async (_, body) => {
    const e = env();

    const res = await worker.fetch(post(body), e);

    expect(res.status).toBe(400);
    expect(e.EMAIL.send).not.toHaveBeenCalled();
  });

  it('only serves POST /send', async () => {
    expect((await worker.fetch(post(valid, { path: '/' }), env())).status).toBe(404);
    expect((await worker.fetch(post(valid, { method: 'GET' }), env())).status).toBe(405);
  });
});
