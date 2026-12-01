import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import type { ProductImage } from '@festpage/types';
import { ProductImagesEditor } from '@/components/ProductImagesEditor';
import { apiFetch } from '@/lib/api';

vi.mock('@/lib/api', () => ({ apiFetch: vi.fn() }));

const api = vi.mocked(apiFetch);

const image = (id: string, position: number): ProductImage => ({
  id,
  url: `https://api.test/media/products/p1/${id}.jpg`,
  alt: null,
  position,
  productId: 'p1',
});

const productWith = (images: ProductImage[]) => ({ id: 'p1', images });

beforeEach(() => api.mockReset());

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

const pictures = () => screen.getAllByRole('img').map((img) => img.getAttribute('src'));

describe('product images editor', () => {
  it('shows the pictures in order with the first one as main', () => {
    render(<ProductImagesEditor productId="p1" initial={[image('b', 1), image('a', 0)]} />);

    expect(pictures()).toEqual([
      'https://api.test/media/products/p1/a.jpg',
      'https://api.test/media/products/p1/b.jpg',
    ]);
    expect(screen.getAllByText('Principal')).toHaveLength(1);
    expect(screen.getByText('Imágenes (2/10)')).toBeTruthy();
  });

  it('uploads each selected file as multipart and shows the result', async () => {
    api.mockResolvedValueOnce(productWith([image('a', 0)])).mockResolvedValueOnce(productWith([image('a', 0), image('b', 1)]));
    render(<ProductImagesEditor productId="p1" initial={[]} />);
    expect(screen.getByText('Este producto todavía no tiene imágenes.')).toBeTruthy();

    const files = [new File(['x'], 'a.jpg', { type: 'image/jpeg' }), new File(['y'], 'b.png', { type: 'image/png' })];
    fireEvent.change(document.getElementById('image-files')!, { target: { files } });

    await waitFor(() => expect(pictures()).toHaveLength(2));
    expect(api).toHaveBeenCalledTimes(2);
    const [path, init] = api.mock.calls[0]!;
    expect(path).toBe('/api/admin/products/p1/images');
    expect(init?.method).toBe('POST');
    expect(init?.body).toBeInstanceOf(FormData);
    expect((init!.body as FormData).get('file')).toMatchObject({ name: 'a.jpg' });
  });

  it('shows the API error when an upload is rejected', async () => {
    api.mockRejectedValueOnce(new Error('Formato no admitido: usa JPEG, PNG o WebP'));
    render(<ProductImagesEditor productId="p1" initial={[]} />);

    fireEvent.change(document.getElementById('image-files')!, {
      target: { files: [new File(['x'], 'a.gif', { type: 'image/gif' })] },
    });

    expect((await screen.findByRole('alert')).textContent).toBe('Formato no admitido: usa JPEG, PNG o WebP');
  });

  it('deletes a picture after confirmation', async () => {
    vi.stubGlobal('confirm', vi.fn(() => true));
    api.mockResolvedValue(undefined);
    render(<ProductImagesEditor productId="p1" initial={[image('a', 0), image('b', 1)]} />);

    fireEvent.click(screen.getAllByRole('button', { name: 'Eliminar' })[0]!);

    await waitFor(() => expect(pictures()).toEqual(['https://api.test/media/products/p1/b.jpg']));
    expect(api).toHaveBeenCalledWith('/api/admin/products/p1/images/a', { method: 'DELETE' });
  });

  it('does not delete when the confirmation is cancelled', () => {
    vi.stubGlobal('confirm', vi.fn(() => false));
    render(<ProductImagesEditor productId="p1" initial={[image('a', 0)]} />);

    fireEvent.click(screen.getByRole('button', { name: 'Eliminar' }));

    expect(api).not.toHaveBeenCalled();
  });

  it('makes a picture the main one by moving it left', async () => {
    api.mockResolvedValue(productWith([image('b', 0), image('a', 1)]));
    render(<ProductImagesEditor productId="p1" initial={[image('a', 0), image('b', 1)]} />);

    fireEvent.click(screen.getAllByRole('button', { name: 'Mover a la izquierda' })[1]!);

    await waitFor(() =>
      expect(api).toHaveBeenCalledWith('/api/admin/products/p1/images/order', {
        method: 'PUT',
        body: JSON.stringify({ imageIds: ['b', 'a'] }),
      }),
    );
    expect(pictures()[0]).toBe('https://api.test/media/products/p1/b.jpg');
  });

  it('restores the previous order when saving it fails', async () => {
    api.mockRejectedValueOnce(new Error('Invalid data'));
    render(<ProductImagesEditor productId="p1" initial={[image('a', 0), image('b', 1)]} />);

    fireEvent.click(screen.getAllByRole('button', { name: 'Mover a la derecha' })[0]!);

    expect((await screen.findByRole('alert')).textContent).toBe('Invalid data');
    expect(pictures()[0]).toBe('https://api.test/media/products/p1/a.jpg');
    expect(api).toHaveBeenCalledTimes(1);
  });
});
