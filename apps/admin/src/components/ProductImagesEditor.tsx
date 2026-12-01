'use client';

import { useRef, useState } from 'react';
import { Button } from '@festpage/ui';
import type { Product, ProductImage } from '@festpage/types';
import { apiFetch } from '@/lib/api';
import { MAX_UPLOAD_BYTES, prepareImage } from '@/lib/prepareImage';

/** Same limit as the API (Product.MAX_IMAGES). */
export const MAX_IMAGES = 10;
const ACCEPTED = 'image/jpeg,image/png,image/webp';

interface Props {
  productId: string;
  initial: ProductImage[];
}

/**
 * Pictures of a product. Every change (upload, delete, reorder) is saved immediately, independently of the
 * product form. The first picture is the main one on the public site.
 */
export function ProductImagesEditor({ productId, initial }: Props) {
  const [images, setImages] = useState<ProductImage[]>(() => [...initial].sort((a, b) => a.position - b.position));
  const [status, setStatus] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const fileInput = useRef<HTMLInputElement>(null);

  const base = `/api/admin/products/${productId}/images`;

  async function handleFiles(files: FileList | null) {
    if (!files || files.length === 0) return;
    const selected = Array.from(files);
    setError('');
    setBusy(true);
    let current = images;
    try {
      for (const [index, original] of selected.entries()) {
        if (current.length >= MAX_IMAGES) {
          setError(`Máximo ${MAX_IMAGES} imágenes por producto`);
          break;
        }
        setStatus(selected.length > 1 ? `Subiendo ${index + 1} de ${selected.length}…` : 'Subiendo…');
        const file = await prepareImage(original);
        if (file.size > MAX_UPLOAD_BYTES) {
          setError(`${original.name}: la imagen supera el tamaño máximo (10 MB)`);
          break;
        }
        const form = new FormData();
        form.append('file', file);
        const product = await apiFetch<Product>(base, { method: 'POST', body: form });
        current = product.images;
        setImages(current);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo subir la imagen');
    } finally {
      setStatus('');
      setBusy(false);
      if (fileInput.current) fileInput.current.value = '';
    }
  }

  async function handleDelete(image: ProductImage) {
    if (!confirm('¿Eliminar esta imagen? No se puede deshacer.')) return;
    setError('');
    setBusy(true);
    try {
      await apiFetch(`${base}/${image.id}`, { method: 'DELETE' });
      setImages((list) => list.filter((i) => i.id !== image.id));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo eliminar la imagen');
    } finally {
      setBusy(false);
    }
  }

  async function move(index: number, offset: -1 | 1) {
    const target = index + offset;
    if (target < 0 || target >= images.length) return;
    const previous = images;
    const reordered = [...images];
    [reordered[index], reordered[target]] = [reordered[target]!, reordered[index]!];
    setImages(reordered);
    setError('');
    setBusy(true);
    try {
      const product = await apiFetch<Product>(`${base}/order`, {
        method: 'PUT',
        body: JSON.stringify({ imageIds: reordered.map((i) => i.id) }),
      });
      setImages(product.images);
    } catch (err) {
      setImages(previous);
      setError(err instanceof Error ? err.message : 'No se pudo cambiar el orden');
    } finally {
      setBusy(false);
    }
  }

  return (
    <section aria-labelledby="images-title">
      <div className="flex items-baseline justify-between">
        <h2 id="images-title" className="text-sm font-medium text-gray-700">
          Imágenes ({images.length}/{MAX_IMAGES})
        </h2>
        <span className="text-xs text-gray-400">Se guardan al momento</span>
      </div>

      {images.length === 0 ? (
        <p className="mt-2 text-sm text-gray-400">Este producto todavía no tiene imágenes.</p>
      ) : (
        <ul className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-3">
          {images.map((image, index) => (
            <li key={image.id} className="overflow-hidden rounded-xl border border-gray-100 bg-gray-50">
              <div className="relative aspect-square">
                <img src={image.url} alt={image.alt ?? `Imagen ${index + 1}`} className="h-full w-full object-cover" />
                {index === 0 && (
                  <span className="absolute left-2 top-2 rounded-full bg-brand-blue-900 px-2 py-0.5 text-xs font-medium text-white">
                    Principal
                  </span>
                )}
              </div>
              <div className="flex flex-wrap items-center justify-between gap-1 p-2">
                <div className="flex gap-1">
                  <Button
                    type="button" size="sm" variant="ghost" disabled={busy || index === 0}
                    onClick={() => move(index, -1)} aria-label="Mover a la izquierda" title="Mover a la izquierda"
                  >
                    ←
                  </Button>
                  <Button
                    type="button" size="sm" variant="ghost" disabled={busy || index === images.length - 1}
                    onClick={() => move(index, 1)} aria-label="Mover a la derecha" title="Mover a la derecha"
                  >
                    →
                  </Button>
                </div>
                <Button type="button" size="sm" variant="danger" disabled={busy} onClick={() => handleDelete(image)}>
                  Eliminar
                </Button>
              </div>
            </li>
          ))}
        </ul>
      )}

      <div className="mt-4 flex flex-wrap items-center gap-3">
        <input
          ref={fileInput} id="image-files" type="file" accept={ACCEPTED} multiple className="sr-only"
          disabled={busy || images.length >= MAX_IMAGES}
          onChange={(e) => handleFiles(e.target.files)}
        />
        <Button
          type="button" variant="outline" loading={busy && status !== ''}
          disabled={busy || images.length >= MAX_IMAGES}
          onClick={() => fileInput.current?.click()}
        >
          Añadir imágenes
        </Button>
        <span className="text-xs text-gray-500">{status || 'JPEG, PNG o WebP. Se reducen a 2000 px antes de subir.'}</span>
      </div>

      {error && <p role="alert" className="mt-2 text-sm text-red-600">{error}</p>}
    </section>
  );
}
