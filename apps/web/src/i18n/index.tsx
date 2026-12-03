'use client';

import { createContext, useContext, type ReactNode } from 'react';
import { messages, type Locale, type Messages } from './messages';
import { localePath } from './locale';

type LanguageCtx = {
  locale: Locale;
  t: Messages;
  /** The link to a (Catalan, unprefixed) path in the current language: `href('/products')` → `/es/products`. */
  href: (path: string) => string;
};

const LanguageContext = createContext<LanguageCtx | null>(null);

/** The language comes from the URL (see ./locale.ts): app/[locale]/layout.tsx passes it in. */
export function LanguageProvider({ locale, children }: { locale: Locale; children: ReactNode }) {
  return (
    <LanguageContext.Provider
      value={{ locale, t: messages[locale] as Messages, href: (path) => localePath(locale, path) }}
    >
      {children}
    </LanguageContext.Provider>
  );
}

export function useT() {
  const ctx = useContext(LanguageContext);
  if (!ctx) throw new Error('useT must be used inside LanguageProvider');
  return ctx;
}

export type { Locale };
