import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import NotificationsPage from '@/app/dashboard/notifications/page';
import { apiFetch } from '@/lib/api';

vi.mock('@/lib/api', () => ({ apiFetch: vi.fn() }));

const api = vi.mocked(apiFetch);
const PATH = '/api/admin/notification-recipients';

const recipient = (id: string, email: string) => ({ id, email, createdAt: '2026-11-01T10:00:00.000Z' });

beforeEach(() => {
  api.mockReset();
  api.mockImplementation(async (path: string, init?: RequestInit) =>
    path === PATH && !init ? [recipient('r1', 'botiga@festdescans.com'), recipient('r2', 'pere@festdescans.com')] : undefined,
  );
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

const listCalls = () => api.mock.calls.filter(([p, init]) => p === PATH && !init);

describe('admin notifications page', () => {
  it('lists the configured emails', async () => {
    render(<NotificationsPage />);

    await screen.findByText('botiga@festdescans.com');
    expect(screen.getByText('pere@festdescans.com')).toBeTruthy();
    expect(screen.getAllByRole('button', { name: 'Eliminar' })).toHaveLength(2);
  });

  it('warns when no email is configured', async () => {
    api.mockImplementation(async () => []);
    render(<NotificationsPage />);

    await screen.findByText(/No hay ningún email configurado/);
  });

  it('shows an error when the list cannot be loaded', async () => {
    api.mockRejectedValue(new Error('Internal Server Error'));
    render(<NotificationsPage />);

    await screen.findByText('Internal Server Error');
  });

  it('adds an email and reloads the list', async () => {
    render(<NotificationsPage />);
    await screen.findByText('botiga@festdescans.com');

    fireEvent.change(screen.getByLabelText('Email'), { target: { value: ' nou@festdescans.com ' } });
    fireEvent.click(screen.getByRole('button', { name: 'Añadir' }));

    await waitFor(() => expect(api).toHaveBeenCalledWith(PATH, {
      method: 'POST',
      body: JSON.stringify({ email: 'nou@festdescans.com' }),
    }));
    await waitFor(() => expect(listCalls()).toHaveLength(2));
    expect((screen.getByLabelText('Email') as HTMLInputElement).value).toBe('');
  });

  it('shows the API error when adding fails (e.g. a duplicate)', async () => {
    api.mockImplementation(async (path: string, init?: RequestInit) => {
      if (init?.method === 'POST') throw new Error('Este email ya está en la lista');
      return [recipient('r1', 'botiga@festdescans.com')];
    });
    render(<NotificationsPage />);
    await screen.findByText('botiga@festdescans.com');

    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'botiga@festdescans.com' } });
    fireEvent.click(screen.getByRole('button', { name: 'Añadir' }));

    await screen.findByText('Este email ya está en la lista');
  });

  it('removes an email after confirmation', async () => {
    vi.stubGlobal('confirm', vi.fn(() => true));
    render(<NotificationsPage />);
    await screen.findByText('pere@festdescans.com');

    fireEvent.click(screen.getAllByRole('button', { name: 'Eliminar' })[1]!);

    await waitFor(() => expect(api).toHaveBeenCalledWith(`${PATH}/r2`, { method: 'DELETE' }));
    await waitFor(() => expect(listCalls()).toHaveLength(2));
  });

  it('does not remove when the confirmation is cancelled', async () => {
    vi.stubGlobal('confirm', vi.fn(() => false));
    render(<NotificationsPage />);
    await screen.findByText('botiga@festdescans.com');

    fireEvent.click(screen.getAllByRole('button', { name: 'Eliminar' })[0]!);

    expect(api).not.toHaveBeenCalledWith(`${PATH}/r1`, expect.anything());
  });
});
