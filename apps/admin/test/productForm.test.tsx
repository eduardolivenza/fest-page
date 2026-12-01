import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import NewProductPage from '@/app/dashboard/products/new/page';
import { apiFetch } from '@/lib/api';
import { translationsFromForm } from '@/lib/productTranslations';

vi.mock('@/lib/api', () => ({ apiFetch: vi.fn() }));
const push = vi.fn();
vi.mock('next/navigation', () => ({ useRouter: () => ({ push, back: vi.fn() }) }));

const api = vi.mocked(apiFetch);

beforeEach(() => {
  api.mockReset();
  push.mockReset();
});

afterEach(cleanup);

describe('product translations', () => {
  it('sends empty Catalan fields as null', () => {
    const fd = new FormData();
    fd.set('name_ca', '  ');
    fd.set('description_ca', ' Ferm ');
    expect(translationsFromForm(fd)).toEqual({ ca: { name: null, description: 'Ferm' } });
  });

  it('creates a product with its Catalan text', async () => {
    api.mockResolvedValue({ id: 'p1' });
    render(<NewProductPage />);

    fireEvent.change(screen.getByLabelText('Nombre (castellano)'), { target: { value: 'Almohada' } });
    fireEvent.change(screen.getByLabelText('Nombre (catalán)'), { target: { value: 'Coixí' } });
    fireEvent.change(screen.getByLabelText('Descripción (catalán)'), { target: { value: 'Viscoelàstic' } });
    fireEvent.change(screen.getByLabelText('Precio base (€)'), { target: { value: '49.9' } });
    fireEvent.change(screen.getByLabelText('Categoría'), { target: { value: 'PILLOW' } });
    fireEvent.submit(screen.getByRole('button', { name: 'Guardar' }).closest('form')!);

    await waitFor(() => expect(api).toHaveBeenCalled());
    const [path, init] = api.mock.calls[0]!;
    expect(path).toBe('/api/admin/products');
    expect(JSON.parse(init!.body as string)).toMatchObject({
      name: 'Almohada',
      slug: 'almohada',
      translations: { ca: { name: 'Coixí', description: 'Viscoelàstic' } },
    });
    await waitFor(() => expect(push).toHaveBeenCalledWith('/dashboard/products/p1/edit'));
  });
});
