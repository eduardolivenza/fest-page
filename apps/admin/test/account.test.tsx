import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import AccountPage from '@/app/dashboard/account/page';
import { apiFetch } from '@/lib/api';

vi.mock('@/lib/api', () => ({ apiFetch: vi.fn() }));
const api = vi.mocked(apiFetch);

beforeEach(() => api.mockReset());
afterEach(cleanup);

function fill(current: string, next: string, confirm: string) {
  fireEvent.change(screen.getByLabelText('Contraseña actual'), { target: { value: current } });
  fireEvent.change(screen.getByLabelText('Contraseña nueva'), { target: { value: next } });
  fireEvent.change(screen.getByLabelText('Repite la contraseña nueva'), { target: { value: confirm } });
  fireEvent.submit(screen.getByRole('button', { name: 'Cambiar contraseña' }).closest('form')!);
}

describe('account page', () => {
  it('changes the password', async () => {
    api.mockResolvedValue(undefined);
    render(<AccountPage />);

    fill('admin123!', 'a much better passphrase', 'a much better passphrase');

    await screen.findByRole('status');
    expect(api).toHaveBeenCalledWith('/api/admin/auth/password', {
      method: 'POST',
      body: JSON.stringify({ currentPassword: 'admin123!', newPassword: 'a much better passphrase' }),
    });
    expect((screen.getByLabelText('Contraseña actual') as HTMLInputElement).value).toBe('');
  });

  it('checks the confirmation before calling the API', () => {
    render(<AccountPage />);

    fill('admin123!', 'a much better passphrase', 'a different passphrase');

    expect(screen.getByRole('alert').textContent).toBe('Las contraseñas nuevas no coinciden');
    expect(api).not.toHaveBeenCalled();
  });

  it('refuses the same password again', () => {
    render(<AccountPage />);

    fill('same long password', 'same long password', 'same long password');

    expect(screen.getByRole('alert').textContent).toBe('La contraseña nueva debe ser distinta de la actual');
    expect(api).not.toHaveBeenCalled();
  });

  it('shows the API error for a wrong current password', async () => {
    api.mockRejectedValueOnce(new Error('La contraseña actual no es correcta'));
    render(<AccountPage />);

    fill('wrong', 'a much better passphrase', 'a much better passphrase');

    await waitFor(() => expect(screen.getByRole('alert').textContent).toBe('La contraseña actual no es correcta'));
  });
});
