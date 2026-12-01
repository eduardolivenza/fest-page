import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import AccountPage from '@/app/dashboard/account/page';
import { apiFetch } from '@/lib/api';

vi.mock('@/lib/api', () => ({ apiFetch: vi.fn() }));
const api = vi.mocked(apiFetch);

const ME = { id: 'u1', email: 'shop@festdescans.com', name: 'Shop', role: 'USER', createdAt: '2026-11-01T10:00:00Z' };
const SESSION = { token: 'new-token', user: { id: 'u1', email: 'shop@festdescans.com', name: 'Shop', role: 'USER' } };

beforeEach(() => {
  api.mockReset();
  localStorage.clear();
  api.mockImplementation(async (path: string, init?: RequestInit) => (path === '/api/admin/auth/me' && !init ? ME : SESSION));
});
afterEach(cleanup);

function fill(current: string, next: string, confirm: string) {
  fireEvent.change(screen.getByLabelText('Contraseña actual'), { target: { value: current } });
  fireEvent.change(screen.getByLabelText('Contraseña nueva'), { target: { value: next } });
  fireEvent.change(screen.getByLabelText('Repite la contraseña nueva'), { target: { value: confirm } });
  fireEvent.submit(screen.getByRole('button', { name: 'Cambiar contraseña' }).closest('form')!);
}

describe('account page', () => {
  it('changes the password and keeps the session with the new token', async () => {
    render(<AccountPage />);

    fill('admin123!', 'a much better passphrase', 'a much better passphrase');

    await screen.findByText(/Contraseña cambiada/);
    expect(api).toHaveBeenCalledWith('/api/admin/auth/password', {
      method: 'POST',
      body: JSON.stringify({ currentPassword: 'admin123!', newPassword: 'a much better passphrase' }),
    });
    expect((screen.getByLabelText('Contraseña actual') as HTMLInputElement).value).toBe('');
    expect(localStorage.getItem('admin_token')).toBe('new-token');
  });

  it('changes the own email and name with the current password', async () => {
    api.mockImplementation(async (path: string, init?: RequestInit) =>
      path === '/api/admin/auth/me' && !init
        ? ME
        : { token: 'profile-token', user: { ...SESSION.user, email: 'jo@festdescans.com', name: 'Jo' } },
    );
    render(<AccountPage />);

    fireEvent.change(await screen.findByLabelText('Email (para iniciar sesión)'), { target: { value: 'jo@festdescans.com' } });
    fireEvent.change(screen.getByLabelText('Nombre'), { target: { value: 'Jo' } });
    fireEvent.change(screen.getByLabelText('Contraseña actual (para confirmar)'), { target: { value: 'secret' } });
    fireEvent.submit(screen.getByRole('button', { name: 'Guardar mis datos' }).closest('form')!);

    await screen.findByText('Datos guardados.');
    expect(api).toHaveBeenCalledWith('/api/admin/auth/me', {
      method: 'PUT',
      body: JSON.stringify({ currentPassword: 'secret', email: 'jo@festdescans.com', name: 'Jo' }),
    });
    expect(localStorage.getItem('admin_token')).toBe('profile-token');
  });

  it('checks the confirmation before calling the API', () => {
    render(<AccountPage />);

    fill('admin123!', 'a much better passphrase', 'a different passphrase');

    expect(screen.getByText('Las contraseñas nuevas no coinciden')).toBeTruthy();
    expect(api).not.toHaveBeenCalledWith('/api/admin/auth/password', expect.anything());
  });

  it('refuses the same password again', () => {
    render(<AccountPage />);

    fill('same long password', 'same long password', 'same long password');

    expect(screen.getByText('La contraseña nueva debe ser distinta de la actual')).toBeTruthy();
    expect(api).not.toHaveBeenCalledWith('/api/admin/auth/password', expect.anything());
  });

  it('shows the API error for a wrong current password', async () => {
    api.mockImplementation(async (path: string, init?: RequestInit) => {
      if (path === '/api/admin/auth/me' && !init) return ME;
      throw new Error('La contraseña actual no es correcta');
    });
    render(<AccountPage />);

    fill('wrong', 'a much better passphrase', 'a much better passphrase');

    await waitFor(() => expect(screen.getByText('La contraseña actual no es correcta')).toBeTruthy());
  });
});
