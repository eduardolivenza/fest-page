'use client';

import { type FormEvent, useEffect, useState } from 'react';
import { Button } from '@festpage/ui';
import { apiFetch } from '@/lib/api';
import type { Faq, FaqText } from '@festpage/types';

const PATH = '/api/admin/faqs';
const MAX_QUESTION = 300;
const MAX_ANSWER = 2000;

type Texts = { ca: FaqText; es: FaqText };
const EMPTY: Texts = { ca: { question: '', answer: '' }, es: { question: '', answer: '' } };

const INPUT =
  'w-full rounded-lg border border-gray-200 px-3 py-2.5 outline-hidden focus:border-brand-blue-500 focus:ring-2 focus:ring-brand-blue-200';

/** Question + answer in both languages; used to add a question and to edit one. */
function FaqForm({ initial, submitLabel, onSubmit, onCancel }: {
  initial: Texts;
  submitLabel: string;
  onSubmit: (texts: Texts) => Promise<void>;
  onCancel: () => void;
}) {
  const [texts, setTexts] = useState<Texts>(initial);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  function set(lang: 'ca' | 'es', field: keyof FaqText, value: string) {
    setTexts((t) => ({ ...t, [lang]: { ...t[lang], [field]: value } }));
  }

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await onSubmit({
        ca: { question: texts.ca.question.trim(), answer: texts.ca.answer.trim() },
        es: { question: texts.es.question.trim(), answer: texts.es.answer.trim() },
      });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo guardar');
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-5 rounded-2xl border border-brand-blue-100 bg-white p-4 shadow-xs sm:p-6">
      {(['ca', 'es'] as const).map((lang) => (
        <fieldset key={lang} className="space-y-2">
          <legend className="text-sm font-semibold text-brand-blue-900">{lang === 'ca' ? 'Catalán' : 'Castellano'}</legend>
          <label className="block text-sm text-gray-600">
            Pregunta
            <input
              required maxLength={MAX_QUESTION} value={texts[lang].question}
              onChange={(e) => set(lang, 'question', e.target.value)} className={`mt-1 ${INPUT}`}
            />
          </label>
          <label className="block text-sm text-gray-600">
            Respuesta
            <textarea
              required maxLength={MAX_ANSWER} rows={5} value={texts[lang].answer}
              onChange={(e) => set(lang, 'answer', e.target.value)} className={`mt-1 ${INPUT}`}
            />
          </label>
        </fieldset>
      ))}
      {error && <p className="text-sm text-red-600">{error}</p>}
      <div className="flex flex-wrap gap-2">
        <Button type="submit" loading={saving}>{submitLabel}</Button>
        <Button type="button" variant="ghost" onClick={onCancel} disabled={saving}>Cancelar</Button>
      </div>
    </form>
  );
}

export default function FaqsPage() {
  const [faqs, setFaqs] = useState<Faq[] | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  /** The question being edited, 'new' while adding one, or null. */
  const [editing, setEditing] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  async function load() {
    try {
      setFaqs(await apiFetch<Faq[]>(PATH));
      setLoadError(null);
    } catch (err) {
      setLoadError(err instanceof Error ? err.message : 'No se pudieron cargar las preguntas');
    }
  }

  useEffect(() => { load(); }, []);

  async function create(texts: Texts) {
    await apiFetch(PATH, { method: 'POST', body: JSON.stringify(texts) });
    setEditing(null);
    await load();
  }

  async function update(id: string, texts: Texts) {
    await apiFetch(`${PATH}/${id}`, { method: 'PUT', body: JSON.stringify(texts) });
    setEditing(null);
    await load();
  }

  async function move(index: number, by: -1 | 1) {
    if (!faqs) return;
    const ids = faqs.map((f) => f.id);
    const [moved] = ids.splice(index, 1);
    ids.splice(index + by, 0, moved!);
    setBusy(moved!);
    try {
      setFaqs(await apiFetch<Faq[]>(`${PATH}/order`, { method: 'PUT', body: JSON.stringify({ ids }) }));
    } catch (err) {
      alert(err instanceof Error ? err.message : 'No se pudo cambiar el orden');
      await load();
    } finally {
      setBusy(null);
    }
  }

  async function remove(faq: Faq) {
    if (!confirm(`¿Eliminar la pregunta «${faq.es.question}» de la web?`)) return;
    setBusy(faq.id);
    try {
      await apiFetch(`${PATH}/${faq.id}`, { method: 'DELETE' });
      await load();
    } catch (err) {
      alert(err instanceof Error ? err.message : 'No se pudo eliminar la pregunta');
    } finally {
      setBusy(null);
    }
  }

  const small = 'rounded-lg border px-3 py-1.5 text-xs font-medium disabled:opacity-40';

  return (
    <div className="max-w-3xl">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <h1 className="font-display text-3xl font-bold text-brand-blue-900">Preguntas frecuentes</h1>
        {editing !== 'new' && <Button onClick={() => setEditing('new')}>Nueva pregunta</Button>}
      </div>
      <p className="mt-2 text-gray-500">
        Se muestran en la página de inicio de la web, en este orden, en catalán y en castellano. Google y los
        asistentes de IA también las leen.
      </p>

      {editing === 'new' && (
        <div className="mt-6">
          <FaqForm initial={EMPTY} submitLabel="Añadir" onSubmit={create} onCancel={() => setEditing(null)} />
        </div>
      )}

      <div className="mt-6 space-y-3">
        {loadError ? (
          <p className="text-red-600">{loadError}</p>
        ) : faqs === null ? (
          <p className="text-gray-400">Cargando…</p>
        ) : faqs.length === 0 ? (
          <p className="rounded-2xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
            No hay preguntas: la web no muestra la sección de preguntas frecuentes.
          </p>
        ) : faqs.map((faq, i) => editing === faq.id ? (
          <FaqForm
            key={faq.id} initial={{ ca: faq.ca, es: faq.es }} submitLabel="Guardar"
            onSubmit={(texts) => update(faq.id, texts)} onCancel={() => setEditing(null)}
          />
        ) : (
          <div key={faq.id} className="rounded-2xl border border-gray-100 bg-white p-4 shadow-xs sm:px-5">
            <p className="font-medium text-brand-blue-900">{faq.ca.question}</p>
            <p className="mt-0.5 text-sm text-gray-500">{faq.es.question}</p>
            <p className="mt-2 line-clamp-2 text-sm text-gray-600">{faq.ca.answer}</p>
            <div className="mt-3 flex flex-wrap gap-1">
              <button
                onClick={() => move(i, -1)} disabled={i === 0 || busy !== null} aria-label="Subir"
                className={`${small} border-gray-200 text-gray-600 hover:bg-gray-50`}
              >
                ↑ Subir
              </button>
              <button
                onClick={() => move(i, 1)} disabled={i === faqs.length - 1 || busy !== null} aria-label="Bajar"
                className={`${small} border-gray-200 text-gray-600 hover:bg-gray-50`}
              >
                ↓ Bajar
              </button>
              <button
                onClick={() => setEditing(faq.id)} disabled={busy !== null}
                className={`${small} border-brand-blue-200 text-brand-blue-700 hover:bg-brand-blue-50`}
              >
                Editar
              </button>
              <button
                onClick={() => remove(faq)} disabled={busy !== null}
                className={`${small} border-red-200 text-red-600 hover:bg-red-50`}
              >
                Eliminar
              </button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
