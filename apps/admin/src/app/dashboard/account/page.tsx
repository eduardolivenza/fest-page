'use client';

import { type FormEvent, useEffect, useState } from 'react';
import { Button } from '@festpage/ui';
import type { AdminUser, LoginResponse } from '@festpage/types';
import { apiFetch } from '@/lib/api';

/** Same limits as the API (AdminPassword). */
const MIN_PASSWORD_LENGTH = 12;
const MAX_PASSWORD_LENGTH = 128;

const INPUT =
  'mt-1 w-full rounded-lg border border-gray-200 px-3 py-2.5 outline-hidden focus:border-brand-blue-500 focus:ring-2 focus:ring-brand-blue-200';

/** The API answers a password or profile change with a new token: older ones stop working. */
function keepSession(response: LoginResponse) {
  localStorage.setItem('admin_token', response.token);
}

export default function AccountPage() {
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [done, setDone] = useState(false);
  const [me, setMe] = useState<AdminUser | null>(null);
  const [profileSaving, setProfileSaving] = useState(false);
  const [profileError, setProfileError] = useState('');
  const [profileDone, setProfileDone] = useState(false);

  useEffect(() => {
    apiFetch<AdminUser>('/api/admin/auth/me').then(setMe).catch(() => setProfileError('No se pudieron cargar tus datos'));
  }, []);

  async function handleProfile(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = e.currentTarget;
    const fd = new FormData(form);
    setProfileError('');
    setProfileDone(false);
    setProfileSaving(true);
    try {
      const response = await apiFetch<LoginResponse>('/api/admin/auth/me', {
        method: 'PUT',
        body: JSON.stringify({
          currentPassword: fd.get('profilePassword'),
          email: fd.get('email'),
          name: fd.get('name'),
        }),
      });
      keepSession(response);
      setMe({ ...me!, ...response.user });
      (form.elements.namedItem('profilePassword') as HTMLInputElement).value = '';
      setProfileDone(true);
    } catch (err) {
      setProfileError(err instanceof Error ? err.message : 'No se pudieron guardar tus datos');
    } finally {
      setProfileSaving(false);
    }
  }

  async function handleSubmit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = e.currentTarget;
    const fd = new FormData(form);
    const currentPassword = fd.get('currentPassword') as string;
    const newPassword = fd.get('newPassword') as string;
    setError('');
    setDone(false);

    if (newPassword !== fd.get('confirmPassword')) {
      setError('Las contraseñas nuevas no coinciden');
      return;
    }
    if (newPassword === currentPassword) {
      setError('La contraseña nueva debe ser distinta de la actual');
      return;
    }

    setSaving(true);
    try {
      keepSession(
        await apiFetch<LoginResponse>('/api/admin/auth/password', {
          method: 'POST',
          body: JSON.stringify({ currentPassword, newPassword }),
        }),
      );
      form.reset();
      setDone(true);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo cambiar la contraseña');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="mx-auto max-w-md">
      <h1 className="font-display text-3xl font-bold text-brand-blue-900">Mi cuenta</h1>

      {me && (
        <form onSubmit={handleProfile} className="mt-8 space-y-5 rounded-2xl border border-gray-100 bg-white p-4 shadow-xs sm:p-6">
          <h2 className="text-sm font-medium text-gray-700">
            Mis datos <span className="font-normal text-gray-400">· {me.role === 'ADMIN' ? 'Administrador' : 'Usuario'}</span>
          </h2>

          <div>
            <label className="block text-sm font-medium text-gray-700" htmlFor="name">Nombre</label>
            <input id="name" name="name" required maxLength={100} defaultValue={me.name} className={INPUT} />
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700" htmlFor="email">Email (para iniciar sesión)</label>
            <input id="email" name="email" type="email" required defaultValue={me.email} autoComplete="username" className={INPUT} />
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700" htmlFor="profilePassword">Contraseña actual (para confirmar)</label>
            <input id="profilePassword" name="profilePassword" type="password" required autoComplete="current-password" className={INPUT} />
          </div>

          {profileError && <p role="alert" className="text-sm text-red-600">{profileError}</p>}
          {profileDone && <p role="status" className="text-sm text-green-700">Datos guardados.</p>}

          <Button type="submit" loading={profileSaving}>Guardar mis datos</Button>
        </form>
      )}

      <form onSubmit={handleSubmit} className="mt-8 space-y-5 rounded-2xl border border-gray-100 bg-white p-4 shadow-xs sm:p-6">
        <h2 className="text-sm font-medium text-gray-700">Cambiar contraseña</h2>

        <div>
          <label className="block text-sm font-medium text-gray-700" htmlFor="currentPassword">Contraseña actual</label>
          <input id="currentPassword" name="currentPassword" type="password" required autoComplete="current-password" className={INPUT} />
        </div>

        <div>
          <label className="block text-sm font-medium text-gray-700" htmlFor="newPassword">Contraseña nueva</label>
          <input
            id="newPassword" name="newPassword" type="password" required autoComplete="new-password"
            minLength={MIN_PASSWORD_LENGTH} maxLength={MAX_PASSWORD_LENGTH} className={INPUT}
          />
          <p className="mt-1 text-xs text-gray-400">
            Mínimo {MIN_PASSWORD_LENGTH} caracteres. Mejor una frase larga o una generada por un gestor de contraseñas.
          </p>
        </div>

        <div>
          <label className="block text-sm font-medium text-gray-700" htmlFor="confirmPassword">Repite la contraseña nueva</label>
          <input
            id="confirmPassword" name="confirmPassword" type="password" required autoComplete="new-password"
            minLength={MIN_PASSWORD_LENGTH} maxLength={MAX_PASSWORD_LENGTH} className={INPUT}
          />
        </div>

        {error && <p role="alert" className="text-sm text-red-600">{error}</p>}
        {done && <p role="status" className="text-sm text-green-700">Contraseña cambiada. Úsala la próxima vez que inicies sesión.</p>}

        <Button type="submit" loading={saving}>Cambiar contraseña</Button>
      </form>
    </div>
  );
}
