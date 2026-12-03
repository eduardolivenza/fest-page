import { notFound } from 'next/navigation';

/** Any URL that matches no page: the language's 404 (./../not-found.tsx), inside the site's layout. */
export default function UnknownPage() {
  notFound();
}
