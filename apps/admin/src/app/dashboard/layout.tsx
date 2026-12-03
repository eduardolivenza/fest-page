'use client';

import { useEffect, useState } from 'react';
import { useRouter, usePathname } from 'next/navigation';
import Link from 'next/link';
import Image from 'next/image';
import type { AdminUser } from '@festpage/types';
import { apiFetch } from '@/lib/api';

const NAV = [
  { href: '/dashboard', label: 'Inicio', icon: '🏠' },
  { href: '/dashboard/products', label: 'Productos', icon: '📦' },
  { href: '/dashboard/contacts', label: 'Contactos', icon: '✉️' },
  { href: '/dashboard/faqs', label: 'Preguntas', icon: '❓' },
  { href: '/dashboard/notifications', label: 'Notificaciones', icon: '🔔' },
  { href: '/dashboard/users', label: 'Usuarios', icon: '👥', adminOnly: true },
  { href: '/dashboard/account', label: 'Mi cuenta', icon: '👤' },
];

export default function DashboardLayout({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const [ready, setReady] = useState(false);
  const [isAdmin, setIsAdmin] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);

  useEffect(() => {
    const token = localStorage.getItem('admin_token');
    if (!token) {
      router.replace('/login');
    } else {
      setReady(true);
      // Only shows or hides the Usuarios link: the API checks the role on every user-management call.
      apiFetch<AdminUser>('/api/admin/auth/me')
        .then((me) => setIsAdmin(me.role === 'ADMIN'))
        .catch(() => setIsAdmin(false));
    }
  }, [router]);

  // Close the phone menu after navigating.
  useEffect(() => setMenuOpen(false), [pathname]);

  function handleLogout() {
    localStorage.removeItem('admin_token');
    router.push('/login');
  }

  if (!ready) return null;

  const items = NAV.filter((item) => !item.adminOnly || isAdmin);

  function navLinks(onNavigate?: () => void) {
    return items.map((item) => (
      <Link
        key={item.href}
        href={item.href}
        onClick={onNavigate}
        aria-current={pathname === item.href ? 'page' : undefined}
        className={[
          'flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors',
          pathname === item.href
            ? 'bg-brand-blue-700 text-white'
            : 'text-brand-blue-200 hover:bg-brand-blue-800 hover:text-white',
        ].join(' ')}
      >
        <span>{item.icon}</span>
        {item.label}
      </Link>
    ));
  }

  const logoutButton = (
    <button
      onClick={handleLogout}
      className="flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium text-brand-blue-200 transition-colors hover:bg-brand-blue-800 hover:text-white"
    >
      <span>🚪</span> Cerrar sesión
    </button>
  );

  return (
    <div className="flex min-h-screen">
      {/* Sidebar */}
      <aside className="hidden w-64 flex-col bg-brand-blue-900 text-white md:flex">
        <div className="border-b border-brand-blue-800 px-6 py-5">
          <Image src="/LOGO_fest.png" alt="Fest Descans" width={120} height={48} className="object-contain" />
          <p className="mt-1 text-xs text-brand-blue-300">Admin</p>
        </div>
        <nav aria-label="Menú principal" className="flex-1 space-y-1 px-3 py-4">
          {navLinks()}
        </nav>
        <div className="border-t border-brand-blue-800 px-3 py-4">{logoutButton}</div>
      </aside>

      {/* Main */}
      <div className="flex min-w-0 flex-1 flex-col">
        {/* Phone: the sidebar is hidden, so the menu opens from the header. */}
        <header className="border-b border-gray-200 bg-white md:hidden">
          <div className="flex items-center justify-between px-4 py-3">
            <Image src="/Logo.PNG" alt="Fest Descans" width={100} height={40} className="object-contain" />
            <button
              type="button"
              onClick={() => setMenuOpen((open) => !open)}
              aria-expanded={menuOpen}
              aria-controls="mobile-menu"
              className="rounded-lg border border-gray-200 px-3 py-2 text-sm font-medium text-brand-blue-900"
            >
              {menuOpen ? '✕ Cerrar' : '☰ Menú'}
            </button>
          </div>
          {menuOpen && (
            <nav id="mobile-menu" aria-label="Menú" className="space-y-1 bg-brand-blue-900 px-3 py-3">
              {navLinks(() => setMenuOpen(false))}
              <div className="border-t border-brand-blue-800 pt-2">{logoutButton}</div>
            </nav>
          )}
        </header>
        <main className="flex-1 p-4 md:p-6">{children}</main>
      </div>
    </div>
  );
}
