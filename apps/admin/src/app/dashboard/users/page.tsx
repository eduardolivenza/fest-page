'use client';

import { type FormEvent, useEffect, useState } from 'react';
import { Button } from '@festpage/ui';
import type { AdminRole, AdminUser } from '@festpage/types';
import { apiFetch } from '@/lib/api';

const PATH = '/api/admin/users';
const ROLE_LABEL: Record<AdminRole, string> = { ADMIN: 'Administrador', USER: 'Usuario' };
const INPUT =
  'w-full rounded-lg border border-gray-200 px-3 py-2 text-sm outline-hidden focus:border-brand-blue-500 focus:ring-2 focus:ring-brand-blue-200';

/** A temporary password shown once, after creating a user or resetting a password. */
interface Issued {
  email: string;
  password: string;
}

export default function UsersPage() {
  const [users, setUsers] = useState<AdminUser[] | null>(null);
  const [me, setMe] = useState<AdminUser | null>(null);
  const [loadError, setLoadError] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState<string | null>(null);
  const [issued, setIssued] = useState<Issued | null>(null);
  const [editing, setEditing] = useState<string | null>(null);

  async function load() {
    try {
      const [list, current] = await Promise.all([
        apiFetch<AdminUser[]>(PATH),
        apiFetch<AdminUser>('/api/admin/auth/me'),
      ]);
      setUsers(list);
      setMe(current);
      setLoadError('');
    } catch (err) {
      setLoadError(err instanceof Error ? err.message : 'No se pudo cargar la lista');
    }
  }

  useEffect(() => { load(); }, []);

  async function run(key: string, action: () => Promise<void>) {
    setBusy(key);
    setError('');
    try {
      await action();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo completar la acción');
    } finally {
      setBusy(null);
    }
  }

  function handleCreate(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = e.currentTarget;
    const fd = new FormData(form);
    run('create', async () => {
      const created = await apiFetch<{ user: AdminUser; temporaryPassword: string }>(PATH, {
        method: 'POST',
        body: JSON.stringify({ email: fd.get('email'), name: fd.get('name'), role: fd.get('role') }),
      });
      setIssued({ email: created.user.email, password: created.temporaryPassword });
      form.reset();
      await load();
    });
  }

  function handleSave(e: FormEvent<HTMLFormElement>, user: AdminUser) {
    e.preventDefault();
    const fd = new FormData(e.currentTarget);
    run(user.id, async () => {
      await apiFetch(`${PATH}/${user.id}`, {
        method: 'PUT',
        body: JSON.stringify({
          email: fd.get('email'),
          name: fd.get('name'),
          // Your own role can't change (the API refuses it too).
          ...(user.id === me?.id ? {} : { role: fd.get('role') }),
        }),
      });
      setEditing(null);
      await load();
    });
  }

  function handleReset(user: AdminUser) {
    if (!confirm(`¿Restablecer la contraseña de ${user.email}? Se cerrarán sus sesiones abiertas.`)) return;
    run(user.id, async () => {
      const { temporaryPassword } = await apiFetch<{ temporaryPassword: string }>(
        `${PATH}/${user.id}/reset-password`,
        { method: 'POST' },
      );
      setIssued({ email: user.email, password: temporaryPassword });
    });
  }

  function handleDelete(user: AdminUser) {
    if (!confirm(`¿Eliminar a ${user.email}? No se puede deshacer.`)) return;
    run(user.id, async () => {
      await apiFetch(`${PATH}/${user.id}`, { method: 'DELETE' });
      await load();
    });
  }

  if (loadError) return <p role="alert" className="text-red-600">{loadError}</p>;
  if (!users || !me) return <p className="text-gray-400">Cargando…</p>;

  return (
    <div className="mx-auto max-w-3xl space-y-8">
      <h1 className="font-display text-3xl font-bold text-brand-blue-900">Usuarios</h1>

      {issued && (
        <div role="status" className="rounded-2xl border border-amber-200 bg-amber-50 p-4 text-sm">
          <p className="font-medium text-amber-900">Contraseña temporal de {issued.email}</p>
          <p className="mt-2 select-all rounded-lg bg-white px-3 py-2 font-mono text-base tracking-wide">{issued.password}</p>
          <p className="mt-2 text-amber-800">
            Cópiala y pásasela por un canal privado: no se volverá a mostrar. Al entrar, que la cambie en Mi cuenta.
          </p>
          <Button type="button" size="sm" variant="ghost" className="mt-2" onClick={() => setIssued(null)}>
            Hecho
          </Button>
        </div>
      )}

      {error && <p role="alert" className="text-sm text-red-600">{error}</p>}

      <ul className="divide-y divide-gray-100 rounded-2xl border border-gray-100 bg-white shadow-xs">
        {users.map((user) => {
          const isMe = user.id === me.id;
          return (
            <li key={user.id} className="p-4">
              {editing === user.id ? (
                <form onSubmit={(e) => handleSave(e, user)} className="grid gap-3 sm:grid-cols-[1fr_1fr_auto]">
                  <input aria-label="Nombre" name="name" required maxLength={100} defaultValue={user.name} className={INPUT} />
                  <input aria-label="Email" name="email" type="email" required defaultValue={user.email} className={INPUT} />
                  <select aria-label="Rol" name="role" defaultValue={user.role} disabled={isMe} className={INPUT}>
                    <option value="USER">{ROLE_LABEL.USER}</option>
                    <option value="ADMIN">{ROLE_LABEL.ADMIN}</option>
                  </select>
                  <div className="flex gap-2 sm:col-span-3">
                    <Button type="submit" size="sm" loading={busy === user.id}>Guardar</Button>
                    <Button type="button" size="sm" variant="outline" onClick={() => setEditing(null)}>Cancelar</Button>
                  </div>
                </form>
              ) : (
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div className="min-w-0">
                    <p className="font-medium text-gray-900">
                      {user.name} {isMe && <span className="text-xs text-gray-400">(tú)</span>}
                    </p>
                    <p className="break-all text-sm text-gray-500">{user.email} · {ROLE_LABEL[user.role]}</p>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    <Button type="button" size="sm" variant="outline" disabled={busy !== null} onClick={() => setEditing(user.id)}>
                      Editar
                    </Button>
                    {!isMe && (
                      <>
                        <Button type="button" size="sm" variant="outline" disabled={busy !== null} onClick={() => handleReset(user)}>
                          Restablecer contraseña
                        </Button>
                        <Button type="button" size="sm" variant="danger" disabled={busy !== null} onClick={() => handleDelete(user)}>
                          Eliminar
                        </Button>
                      </>
                    )}
                  </div>
                </div>
              )}
            </li>
          );
        })}
      </ul>

      <form onSubmit={handleCreate} className="space-y-4 rounded-2xl border border-gray-100 bg-white p-4 shadow-xs sm:p-6">
        <h2 className="text-sm font-medium text-gray-700">Nuevo usuario</h2>
        <div className="grid gap-3 sm:grid-cols-3">
          <input aria-label="Nombre del nuevo usuario" name="name" required maxLength={100} placeholder="Nombre" className={INPUT} />
          <input aria-label="Email del nuevo usuario" name="email" type="email" required placeholder="email@ejemplo.com" className={INPUT} />
          <select aria-label="Rol del nuevo usuario" name="role" defaultValue="USER" className={INPUT}>
            <option value="USER">{ROLE_LABEL.USER}</option>
            <option value="ADMIN">{ROLE_LABEL.ADMIN}</option>
          </select>
        </div>
        <p className="text-xs text-gray-400">
          Se genera una contraseña temporal que verás una sola vez. Los administradores pueden gestionar usuarios; los
          usuarios, el resto del back office y su propia cuenta.
        </p>
        <Button type="submit" loading={busy === 'create'}>Crear usuario</Button>
      </form>
    </div>
  );
}
