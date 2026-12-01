import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import UsersPage from '@/app/dashboard/users/page';
import { apiFetch } from '@/lib/api';

vi.mock('@/lib/api', () => ({ apiFetch: vi.fn() }));
const api = vi.mocked(apiFetch);

const admin = { id: 'a1', email: 'admin@festdescans.com', name: 'Admin', role: 'ADMIN', createdAt: '2026-11-01T10:00:00Z' };
const shop = { id: 'u1', email: 'shop@festdescans.com', name: 'Shop', role: 'USER', createdAt: '2026-11-02T10:00:00Z' };

beforeEach(() => {
  api.mockReset();
  api.mockImplementation(async (path: string, init?: RequestInit) => {
    if (path === '/api/admin/auth/me') return admin;
    if (path === '/api/admin/users' && !init) return [admin, shop];
    if (path === '/api/admin/users') return { user: { ...shop, id: 'u2', email: 'new@festdescans.com' }, temporaryPassword: 'k7Rm-q2Xw-Hp9c-Tz4n' };
    if (path.endsWith('/reset-password')) return { temporaryPassword: 'Ab3d-Ef4g-Hj5k-Mn6p' };
    return undefined;
  });
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

const row = (email: string) => screen.getByText(new RegExp(email)).closest('li')!;

describe('users page', () => {
  it('lists users and hides delete and reset on your own row', async () => {
    render(<UsersPage />);

    await screen.findByText(/shop@festdescans.com/);
    expect(within(row('admin@festdescans.com')).queryByRole('button', { name: 'Eliminar' })).toBeNull();
    expect(within(row('admin@festdescans.com')).queryByRole('button', { name: 'Restablecer contraseña' })).toBeNull();
    expect(within(row('shop@festdescans.com')).getByRole('button', { name: 'Eliminar' })).toBeTruthy();
  });

  it('creates a user and shows the temporary password once', async () => {
    render(<UsersPage />);
    await screen.findByText(/shop@festdescans.com/);

    fireEvent.change(screen.getByLabelText('Nombre del nuevo usuario'), { target: { value: 'Nou' } });
    fireEvent.change(screen.getByLabelText('Email del nuevo usuario'), { target: { value: 'new@festdescans.com' } });
    fireEvent.change(screen.getByLabelText('Rol del nuevo usuario'), { target: { value: 'ADMIN' } });
    fireEvent.submit(screen.getByRole('button', { name: 'Crear usuario' }).closest('form')!);

    expect((await screen.findByRole('status')).textContent).toContain('k7Rm-q2Xw-Hp9c-Tz4n');
    expect(api).toHaveBeenCalledWith('/api/admin/users', {
      method: 'POST',
      body: JSON.stringify({ email: 'new@festdescans.com', name: 'Nou', role: 'ADMIN' }),
    });
    fireEvent.click(screen.getByRole('button', { name: 'Hecho' }));
    expect(screen.queryByText('k7Rm-q2Xw-Hp9c-Tz4n')).toBeNull();
  });

  it('resets a password after confirmation', async () => {
    vi.stubGlobal('confirm', vi.fn(() => true));
    render(<UsersPage />);
    await screen.findByText(/shop@festdescans.com/);

    fireEvent.click(within(row('shop@festdescans.com')).getByRole('button', { name: 'Restablecer contraseña' }));

    expect((await screen.findByRole('status')).textContent).toContain('Ab3d-Ef4g-Hj5k-Mn6p');
    expect(api).toHaveBeenCalledWith('/api/admin/users/u1/reset-password', { method: 'POST' });
  });

  it('deletes only after confirmation', async () => {
    const confirm = vi.fn(() => false);
    vi.stubGlobal('confirm', confirm);
    render(<UsersPage />);
    await screen.findByText(/shop@festdescans.com/);

    fireEvent.click(within(row('shop@festdescans.com')).getByRole('button', { name: 'Eliminar' }));
    expect(api).not.toHaveBeenCalledWith('/api/admin/users/u1', { method: 'DELETE' });

    confirm.mockReturnValue(true);
    fireEvent.click(within(row('shop@festdescans.com')).getByRole('button', { name: 'Eliminar' }));
    await waitFor(() => expect(api).toHaveBeenCalledWith('/api/admin/users/u1', { method: 'DELETE' }));
  });

  it('does not send a role when editing yourself', async () => {
    render(<UsersPage />);
    await screen.findByText(/shop@festdescans.com/);

    fireEvent.click(within(row('admin@festdescans.com')).getByRole('button', { name: 'Editar' }));
    expect((screen.getByLabelText('Rol') as HTMLSelectElement).disabled).toBe(true);
    fireEvent.change(screen.getByLabelText('Nombre'), { target: { value: 'Edu' } });
    fireEvent.submit(screen.getByRole('button', { name: 'Guardar' }).closest('form')!);

    await waitFor(() =>
      expect(api).toHaveBeenCalledWith('/api/admin/users/a1', {
        method: 'PUT',
        body: JSON.stringify({ email: 'admin@festdescans.com', name: 'Edu' }),
      }),
    );
  });

  it('shows the API answer to a user without the admin role', async () => {
    api.mockImplementation(async (path: string) => {
      if (path === '/api/admin/auth/me') return shop;
      throw new Error('Solo un administrador puede gestionar usuarios');
    });
    render(<UsersPage />);

    expect((await screen.findByRole('alert')).textContent).toBe('Solo un administrador puede gestionar usuarios');
  });
});
