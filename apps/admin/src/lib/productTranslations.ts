/**
 * The product form's translation fields as the API expects them. The base fields (name, description) are the
 * Spanish text; empty Catalan fields are sent as null and the public site shows the Spanish text instead.
 */
export function translationsFromForm(fd: FormData) {
  const text = (key: string) => ((fd.get(key) as string | null) ?? '').trim() || null;
  return { ca: { name: text('name_ca'), description: text('description_ca') } };
}
