import type { Metadata } from 'next';
import { isLocale, localeAlternates } from '@/i18n/locale';
import { messages } from '@/i18n/messages';

// contact/page.tsx is a client component, so its metadata lives here.
export async function generateMetadata({ params }: { params: Promise<{ locale: string }> }): Promise<Metadata> {
  const { locale } = await params;
  if (!isLocale(locale)) return {};
  return { title: messages[locale].contact.title, alternates: localeAlternates(locale, '/contact') };
}

export default function ContactLayout({ children }: { children: React.ReactNode }) {
  return children;
}
