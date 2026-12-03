import { serializeJsonLd } from '@/lib/structuredData';

/** schema.org structured data in the page's HTML (server component: no JavaScript needed to read it). */
export function JsonLd({ data }: { data: Record<string, unknown> }) {
  return <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: serializeJsonLd(data) }} />;
}
