import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import FaqsPage from '@/app/dashboard/faqs/page';
import { apiFetch } from '@/lib/api';

vi.mock('@/lib/api', () => ({ apiFetch: vi.fn() }));

const api = vi.mocked(apiFetch);
const PATH = '/api/admin/faqs';
const T = '2026-11-01T10:00:00.000Z';

const faq = (id: string, position: number) => ({
  id,
  position,
  ca: { question: `Pregunta ${id}?`, answer: `Resposta ${id}.` },
  es: { question: `¿Pregunta ${id}?`, answer: `Respuesta ${id}.` },
  createdAt: T,
  updatedAt: T,
});

beforeEach(() => {
  api.mockReset();
  api.mockImplementation(async (path: string, init?: RequestInit) => {
    if (path === PATH && !init) return [faq('f1', 0), faq('f2', 1)];
    if (path === `${PATH}/order`) return [faq('f2', 0), faq('f1', 1)];
    return undefined;
  });
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

const card = async (question: string) => (await screen.findByText(question)).parentElement!;

describe('admin FAQ page', () => {
  it('lists the questions in both languages, first and last can only move one way', async () => {
    render(<FaqsPage />);

    const first = within(await card('Pregunta f1?'));
    expect(first.getByText('¿Pregunta f1?')).toBeTruthy();
    expect((first.getByRole('button', { name: 'Subir' }) as HTMLButtonElement).disabled).toBe(true);
    const last = within(await card('Pregunta f2?'));
    expect((last.getByRole('button', { name: 'Bajar' }) as HTMLButtonElement).disabled).toBe(true);
  });

  it('adds a question with both languages', async () => {
    render(<FaqsPage />);
    await screen.findByText('Pregunta f1?');

    fireEvent.click(screen.getByRole('button', { name: 'Nueva pregunta' }));
    const [qCa, qEs] = screen.getAllByLabelText('Pregunta');
    const [aCa, aEs] = screen.getAllByLabelText('Respuesta');
    fireEvent.change(qCa!, { target: { value: ' Porteu a domicili? ' } });
    fireEvent.change(aCa!, { target: { value: 'Sí.' } });
    fireEvent.change(qEs!, { target: { value: '¿Lleváis a domicilio?' } });
    fireEvent.change(aEs!, { target: { value: 'Sí.' } });
    fireEvent.click(screen.getByRole('button', { name: 'Añadir' }));

    await waitFor(() =>
      expect(api).toHaveBeenCalledWith(PATH, {
        method: 'POST',
        body: JSON.stringify({
          ca: { question: 'Porteu a domicili?', answer: 'Sí.' },
          es: { question: '¿Lleváis a domicilio?', answer: 'Sí.' },
        }),
      }),
    );
    await waitFor(() => expect(screen.queryByRole('button', { name: 'Añadir' })).toBeNull());
  });

  it('edits a question', async () => {
    render(<FaqsPage />);
    fireEvent.click(within(await card('Pregunta f2?')).getByRole('button', { name: 'Editar' }));

    fireEvent.change(screen.getAllByLabelText('Respuesta')[1]!, { target: { value: 'Nueva respuesta.' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() =>
      expect(api).toHaveBeenCalledWith(`${PATH}/f2`, {
        method: 'PUT',
        body: JSON.stringify({ ca: faq('f2', 1).ca, es: { question: '¿Pregunta f2?', answer: 'Nueva respuesta.' } }),
      }),
    );
  });

  it('moves a question down', async () => {
    render(<FaqsPage />);
    fireEvent.click(within(await card('Pregunta f1?')).getByRole('button', { name: 'Bajar' }));

    await waitFor(() =>
      expect(api).toHaveBeenCalledWith(`${PATH}/order`, { method: 'PUT', body: JSON.stringify({ ids: ['f2', 'f1'] }) }),
    );
  });

  it('deletes only after confirming', async () => {
    const confirm = vi.fn().mockReturnValueOnce(false).mockReturnValueOnce(true);
    vi.stubGlobal('confirm', confirm);
    render(<FaqsPage />);
    const remove = within(await card('Pregunta f1?')).getByRole('button', { name: 'Eliminar' });

    fireEvent.click(remove);
    expect(api).not.toHaveBeenCalledWith(`${PATH}/f1`, { method: 'DELETE' });

    fireEvent.click(remove);
    await waitFor(() => expect(api).toHaveBeenCalledWith(`${PATH}/f1`, { method: 'DELETE' }));
  });

  it('explains that the site hides the section when there are no questions', async () => {
    api.mockImplementation(async () => []);
    render(<FaqsPage />);
    await screen.findByText(/No hay preguntas/);
  });
});
