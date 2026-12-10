import type { Metadata } from 'next';
import { notFound } from 'next/navigation';
import '../globals.css';
import { Navbar } from '@/components/Navbar';
import { Footer } from '@/components/Footer';
import { JsonLd } from '@/components/JsonLd';
import { LanguageProvider } from '@/i18n';
import { isLocale, LOCALES, OG_LOCALE } from '@/i18n/locale';
import { messages } from '@/i18n/messages';
import { SITE_URL } from '@/lib/site';
import { storeJsonLd } from '@/lib/structuredData';

type Props = { params: Promise<{ locale: string }> };

/** Only `ca` and `es`: any other first segment is a 404 (src/proxy.ts sends Catalan URLs here as `ca`). */
export const dynamicParams = false;
export function generateStaticParams() {
  return LOCALES.map((locale) => ({ locale }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { locale } = await params;
  if (!isLocale(locale)) return {};
  const meta = messages[locale].meta;
  return {
    metadataBase: new URL(SITE_URL),
    title: { default: meta.title, template: meta.titleTemplate },
    description: meta.description,
    // Share preview (WhatsApp, social networks) for every page; product pages replace it with their own picture.
    openGraph: {
      type: 'website',
      siteName: 'Fest Descans',
      locale: OG_LOCALE[locale],
      title: meta.title,
      description: meta.description,
      images: [{ url: '/store/facade-1.jpg', alt: messages[locale].home.gallery.altFacade }],
    },
    twitter: { card: 'summary_large_image' },
    // Bing Webmaster Tools ownership check: renders <meta name="msvalidate.01" ...>; keep it or Bing un-verifies the site.
    verification: { other: { 'msvalidate.01': '02787E751D38AE2D54A3A32B257FE00F' } },
  };
}

export default async function RootLayout({ children, params }: Props & { children: React.ReactNode }) {
  const { locale } = await params;
  if (!isLocale(locale)) notFound();
  return (
    <html lang={locale}>
      <body className="flex min-h-screen flex-col">
        <JsonLd data={storeJsonLd(locale)} />
        <LanguageProvider locale={locale}>
          <Navbar />
          <main className="flex-1">{children}</main>
          <Footer />
        </LanguageProvider>
      </body>
    </html>
  );
}
