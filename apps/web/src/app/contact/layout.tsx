import type { Metadata } from 'next';

// contact/page.tsx is a client component, so its metadata lives here.
export const metadata: Metadata = { title: 'Contacte', alternates: { canonical: '/contact' } };

export default function ContactLayout({ children }: { children: React.ReactNode }) {
  return children;
}
