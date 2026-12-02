import type { Metadata } from 'next';
import { HomeContent } from './_components/HomeContent';

export const metadata: Metadata = { alternates: { canonical: '/' } };

export default function HomePage() {
  return <HomeContent />;
}
