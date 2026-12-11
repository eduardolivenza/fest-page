'use client';

import { useRef, useState } from 'react';
import { Button } from '@festpage/ui';
import { useT } from '@/i18n';
import { Turnstile, TURNSTILE_SITE_KEY, type TurnstileHandle } from '@/components/Turnstile';
import { STORE } from '@/lib/store';

/** The API's limits (CreateContactRequest): checked here first so the visitor is told what to fix. */
const NAME_MIN = 2;
const NAME_MAX = 100;
const MESSAGE_MIN = 10;
const MESSAGE_MAX = 2000;

type Status = 'idle' | 'sending' | 'success' | 'error' | 'invalid' | 'captcha';
type FieldErrors = { name?: boolean; message?: boolean };

export default function ContactPage() {
  const { t } = useT();
  const c = t.contact;
  const [status, setStatus] = useState<Status>('idle');
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [turnstileToken, setTurnstileToken] = useState<string | null>(null);
  const turnstileRef = useRef<TurnstileHandle>(null);

  const hours = [
    { days: c.hours.weekdays, time: '10:00 – 14:00 / 16:30 – 20:00' },
    { days: c.hours.weekend, time: c.hours.closed },
  ];

  async function handleSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const formData = new FormData(e.currentTarget);

    const errors: FieldErrors = {
      name: String(formData.get('name') ?? '').trim().length < NAME_MIN,
      message: String(formData.get('message') ?? '').trim().length < MESSAGE_MIN,
    };
    setFieldErrors(errors);
    if (errors.name || errors.message) {
      setStatus('idle');
      return;
    }

    setStatus('sending');
    const body = {
      name: formData.get('name'),
      email: formData.get('email'),
      phone: formData.get('phone') || undefined,
      message: formData.get('message'),
      turnstileToken: turnstileToken ?? undefined,
    };

    try {
      const res = await fetch(`${process.env['NEXT_PUBLIC_API_URL']}/api/contacts`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      });

      if (res.ok) {
        setStatus('success');
        (e.target as HTMLFormElement).reset();
      } else {
        // 400: data the API refuses; 403: the anti-bot check failed. Anything else is our problem.
        setStatus(res.status === 400 ? 'invalid' : res.status === 403 ? 'captcha' : 'error');
        turnstileRef.current?.reset();
      }
    } catch {
      setStatus('error');
      turnstileRef.current?.reset();
    }
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-16">
      <h1 className="font-display text-4xl font-bold text-brand-blue-900">{c.title}</h1>
      <p className="mt-3 text-gray-600">{c.subtitle}</p>

      <div className="mt-12 grid gap-12 lg:grid-cols-2">
        {/* Left — store info + form */}
        <div className="space-y-10">
          <div className="space-y-5">
            <InfoRow icon="📍" label={c.labels.address}>
              <a
                href={STORE.mapsUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="hover:text-brand-blue-700 hover:underline"
              >
                {STORE.street}<br />{STORE.city}
              </a>
            </InfoRow>

            <InfoRow icon="📞" label={c.labels.phone}>
              <a href={`tel:${STORE.phone.replace(/\s/g, '')}`} className="hover:text-brand-blue-700 hover:underline">
                {STORE.phone}
              </a>
            </InfoRow>

            <InfoRow icon="✉️" label={c.labels.email}>
              <a href={`mailto:${STORE.email}`} className="hover:text-brand-blue-700 hover:underline">
                {STORE.email}
              </a>
            </InfoRow>

            <InfoRow icon="🕐" label={c.labels.hours}>
              <ul className="space-y-0.5">
                {hours.map((h) => (
                  <li key={h.days} className="flex gap-2">
                    <span className="w-36 shrink-0 text-gray-500">{h.days}</span>
                    <span>{h.time}</span>
                  </li>
                ))}
              </ul>
            </InfoRow>
          </div>

          {/* Contact form */}
          <div>
            <h2 className="font-display text-2xl font-bold text-brand-blue-900">{c.form.title}</h2>

            {status === 'success' ? (
              <div className="mt-6 rounded-2xl bg-brand-green-100 p-8 text-center">
                <p className="text-2xl">✅</p>
                <p className="mt-2 font-semibold text-green-800">{c.form.successTitle}</p>
                <p className="text-green-700">{c.form.successMsg}</p>
              </div>
            ) : (
              <form onSubmit={handleSubmit} className="mt-6 space-y-4">
                <div className="grid gap-4 sm:grid-cols-2">
                  <div>
                    <label className="block text-sm font-medium text-gray-700" htmlFor="name">{c.form.name}</label>
                    <input
                      id="name" name="name" type="text" required maxLength={NAME_MAX}
                      aria-invalid={fieldErrors.name || undefined}
                      aria-describedby={fieldErrors.name ? 'name-error' : undefined}
                      onChange={() => fieldErrors.name && setFieldErrors((f) => ({ ...f, name: false }))}
                      className="mt-1 w-full rounded-xl border border-gray-200 px-4 py-3 outline-hidden focus:border-brand-blue-500 focus:ring-2 focus:ring-brand-blue-200"
                    />
                    {fieldErrors.name && (
                      <p id="name-error" className="mt-1 text-sm text-red-600">{c.form.nameTooShort}</p>
                    )}
                  </div>
                  <div>
                    <label className="block text-sm font-medium text-gray-700" htmlFor="phone">{c.form.phone}</label>
                    <input
                      id="phone" name="phone" type="tel"
                      className="mt-1 w-full rounded-xl border border-gray-200 px-4 py-3 outline-hidden focus:border-brand-blue-500 focus:ring-2 focus:ring-brand-blue-200"
                    />
                  </div>
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700" htmlFor="email">{c.form.email}</label>
                  <input
                    id="email" name="email" type="email" required
                    className="mt-1 w-full rounded-xl border border-gray-200 px-4 py-3 outline-hidden focus:border-brand-blue-500 focus:ring-2 focus:ring-brand-blue-200"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-700" htmlFor="message">{c.form.message}</label>
                  <textarea
                    id="message" name="message" required rows={5} maxLength={MESSAGE_MAX}
                    aria-invalid={fieldErrors.message || undefined}
                    aria-describedby="message-hint"
                    onChange={() => fieldErrors.message && setFieldErrors((f) => ({ ...f, message: false }))}
                    className="mt-1 w-full rounded-xl border border-gray-200 px-4 py-3 outline-hidden focus:border-brand-blue-500 focus:ring-2 focus:ring-brand-blue-200"
                  />
                  <p id="message-hint" className={`mt-1 text-sm ${fieldErrors.message ? 'text-red-600' : 'text-gray-500'}`}>
                    {fieldErrors.message ? c.form.messageTooShort : c.form.messageHint}
                  </p>
                </div>
                {TURNSTILE_SITE_KEY && <Turnstile ref={turnstileRef} onToken={setTurnstileToken} />}
                {(status === 'error' || status === 'invalid' || status === 'captcha') && (
                  <p role="alert" className="text-sm text-red-600">
                    {status === 'invalid' ? c.form.invalid : status === 'captcha' ? c.form.captcha : c.form.error}
                  </p>
                )}
                <Button
                  type="submit"
                  loading={status === 'sending'}
                  disabled={Boolean(TURNSTILE_SITE_KEY) && !turnstileToken}
                  className="w-full"
                >
                  {c.form.send}
                </Button>
              </form>
            )}
          </div>
        </div>

        {/* Right — map */}
        <div className="flex flex-col gap-6">
          <div className="overflow-hidden rounded-2xl border border-gray-100 shadow-xs">
            <iframe
              src={STORE.mapsEmbed}
              width="100%"
              height="420"
              style={{ border: 0 }}
              allowFullScreen
              loading="lazy"
              referrerPolicy="no-referrer-when-downgrade"
              title={c.map.iframeTitle}
            />
          </div>
          <a
            href={STORE.mapsUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center justify-center gap-2 rounded-xl border border-brand-blue-200 px-4 py-2.5 text-sm font-medium text-brand-blue-700 transition-colors hover:bg-brand-blue-50"
          >
            <span>📍</span> {c.map.openMaps}
          </a>
        </div>
      </div>
    </div>
  );
}

function InfoRow({ icon, label, children }: { icon: string; label: string; children: React.ReactNode }) {
  return (
    <div className="flex gap-4">
      <span className="mt-0.5 text-xl">{icon}</span>
      <div>
        <p className="text-xs font-semibold uppercase tracking-wider text-gray-400">{label}</p>
        <div className="mt-0.5 text-gray-800">{children}</div>
      </div>
    </div>
  );
}
