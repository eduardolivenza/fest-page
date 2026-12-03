import type { Metadata } from 'next';
import './globals.css';
import { Navbar } from '@/components/Navbar';
import { Footer } from '@/components/Footer';
import { LanguageProvider } from '@/i18n';
import { SITE_URL } from '@/lib/site';
import { JsonLd } from '@/components/JsonLd';
import { storeJsonLd } from '@/lib/structuredData';
import { messages } from '@/i18n/messages';

const meta = messages.ca.meta;

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title: { default: meta.title, template: meta.titleTemplate },
  description: meta.description,
  // Share preview (WhatsApp, social networks) for every page; product pages replace it with their own picture.
  openGraph: {
    type: 'website',
    siteName: 'Fest Descans',
    locale: 'ca_ES',
    title: meta.title,
    description: meta.description,
    images: [{ url: '/store/facade-1.jpg', alt: messages.ca.home.gallery.altFacade }],
  },
  twitter: { card: 'summary_large_image' },
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="ca">
      <body className="flex min-h-screen flex-col">
        <JsonLd data={storeJsonLd()} />
        <LanguageProvider>
          <Navbar />
          <main className="flex-1">{children}</main>
          <Footer />
        </LanguageProvider>
      </body>
    </html>
  );
}
