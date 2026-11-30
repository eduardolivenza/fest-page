/** Longest side of uploaded pictures: plenty for a product page, far lighter than a phone photo. */
export const MAX_IMAGE_SIDE = 2000;
/** The API's hard limit. */
export const MAX_UPLOAD_BYTES = 10 * 1024 * 1024;

const SMALL_ENOUGH_BYTES = 1.5 * 1024 * 1024;

/**
 * Downscales a picture in the browser before uploading it (phone photos are often 4000+ px and 5+ MB), as WebP
 * (JPEG where the browser cannot encode WebP). Returns the original file when it is already small, or when the
 * browser cannot decode it (the API then decides whether the format is acceptable).
 */
export async function prepareImage(file: File): Promise<File> {
  if (typeof createImageBitmap !== 'function' || typeof document === 'undefined') return file;

  let bitmap: ImageBitmap;
  try {
    bitmap = await createImageBitmap(file, { imageOrientation: 'from-image' });
  } catch {
    return file;
  }

  try {
    const scale = Math.min(1, MAX_IMAGE_SIDE / Math.max(bitmap.width, bitmap.height));
    if (scale === 1 && file.size <= SMALL_ENOUGH_BYTES) return file;

    const canvas = document.createElement('canvas');
    canvas.width = Math.round(bitmap.width * scale);
    canvas.height = Math.round(bitmap.height * scale);
    const context = canvas.getContext('2d');
    if (!context) return file;
    context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);

    let blob = await toBlob(canvas, 'image/webp', 0.85);
    let extension = 'webp';
    // Browsers that cannot encode WebP silently return PNG instead.
    if (!blob || blob.type !== 'image/webp') {
      blob = await toBlob(canvas, 'image/jpeg', 0.85);
      extension = 'jpg';
    }
    if (!blob || blob.size >= file.size) return file;

    const name = file.name.replace(/\.[^.]*$/, '') || 'imagen';
    return new File([blob], `${name}.${extension}`, { type: blob.type });
  } finally {
    bitmap.close();
  }
}

function toBlob(canvas: HTMLCanvasElement, type: string, quality: number): Promise<Blob | null> {
  return new Promise((resolve) => canvas.toBlob(resolve, type, quality));
}
