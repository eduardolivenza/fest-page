'use client';

import { type FormEvent, useEffect, useState } from 'react';
import { Button } from '@festpage/ui';
import { apiFetch } from '@/lib/api';
import type { NotificationRecipient } from '@festpage/types';

const PATH = '/api/admin/notification-recipients';

export default function NotificationsPage() {
  const [recipients, setRecipients] = useState<NotificationRecipient[] | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [email, setEmail] = useState('');
  const [adding, setAdding] = useState(false);
  const [addError, setAddError] = useState<string | null>(null);
  const [removing, setRemoving] = useState<string | null>(null);

  async function load() {
    try {
      setRecipients(await apiFetch<NotificationRecipient[]>(PATH));
      setLoadError(null);
    } catch (err) {
      setLoadError(err instanceof Error ? err.message : 'No se pudo cargar la lista');
    }
  }

  useEffect(() => { load(); }, []);

  async function handleAdd(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setAdding(true);
    setAddError(null);
    try {
      await apiFetch(PATH, { method: 'POST', body: JSON.stringify({ email: email.trim() }) });
      setEmail('');
      await load();
    } catch (err) {
      setAddError(err instanceof Error ? err.message : 'No se pudo añadir el email');
    } finally {
      setAdding(false);
    }
  }

  async function handleRemove(r: NotificationRecipient) {
    if (!confirm(`¿Dejar de enviar los mensajes a ${r.email}?`)) return;
    setRemoving(r.id);
    try {
      await apiFetch(`${PATH}/${r.id}`, { method: 'DELETE' });
      await load();
    } catch (err) {
      alert(err instanceof Error ? err.message : 'No se pudo eliminar el email');
    } finally {
      setRemoving(null);
    }
  }

  return (
    <div className="max-w-2xl">
      <h1 className="font-display text-3xl font-bold text-brand-blue-900">Notificaciones</h1>
      <p className="mt-2 text-gray-500">
        Cada mensaje del formulario de contacto se reenvía a estos emails. Puedes responder al cliente
        directamente desde el correo.
      </p>

      <form onSubmit={handleAdd} className="mt-6 flex flex-col gap-2 sm:flex-row sm:items-start">
        <div className="flex-1">
          <label className="sr-only" htmlFor="recipient-email">Email</label>
          <input
            id="recipient-email" type="email" required maxLength={254} placeholder="nombre@ejemplo.com"
            value={email} onChange={(e) => setEmail(e.target.value)}
            className="w-full rounded-lg border border-gray-200 px-3 py-2.5 outline-hidden focus:border-brand-blue-500 focus:ring-2 focus:ring-brand-blue-200"
          />
          {addError && <p className="mt-1 text-sm text-red-600">{addError}</p>}
        </div>
        <Button type="submit" loading={adding}>Añadir</Button>
      </form>

      <div className="mt-6 space-y-2">
        {loadError ? (
          <p className="text-red-600">{loadError}</p>
        ) : recipients === null ? (
          <p className="text-gray-400">Cargando…</p>
        ) : recipients.length === 0 ? (
          <p className="rounded-2xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
            No hay ningún email configurado: los mensajes solo se guardan en Contactos.
          </p>
        ) : recipients.map((r) => (
          <div key={r.id} className="flex items-center justify-between gap-4 rounded-2xl border border-gray-100 bg-white px-5 py-3 shadow-xs">
            <p className="truncate font-medium text-brand-blue-900">{r.email}</p>
            <button
              onClick={() => handleRemove(r)}
              disabled={removing === r.id}
              className="shrink-0 rounded-lg border border-red-200 px-3 py-1.5 text-xs font-medium text-red-600 hover:bg-red-50 disabled:opacity-40"
            >
              Eliminar
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}
