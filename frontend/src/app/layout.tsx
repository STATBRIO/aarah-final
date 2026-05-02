import '@/app/globals.css';
import type { Metadata } from 'next';
import { AuthProvider } from '@/context/AuthContext';
import { CartProvider } from '@/context/CartContext';
import { StoreProvider } from '@/context/StoreContext';
import QueryProvider from '@/components/providers/QueryProvider';

export const metadata: Metadata = {
  metadataBase: new URL('https://aarah.in'),
  title: 'AARAH — Maternity & Nursing Wear',
  description:
    'Premium maternity and nursing wear crafted for the modern Indian mother. Breathable fabrics, thoughtful silhouettes, discreet feeding access.',
  keywords:
    'maternity wear, nursing wear, feeding kurta, maternity kurti, breastfeeding clothes, India',
  openGraph: {
    title: 'AARAH — Maternity & Nursing Wear',
    description: 'Beautiful through every stage of motherhood.',
    type: 'website',
    url: 'https://aarah.in',
    siteName: 'AARAH',
    images: [
      {
        url: '/assets/images/og-image.jpg',
        width: 1200,
        height: 630,
        alt: 'AARAH — Maternity & Nursing Wear',
      },
    ],
  },
  twitter: {
    card: 'summary_large_image',
    title: 'AARAH — Maternity & Nursing Wear',
    description: 'Beautiful through every stage of motherhood.',
    images: ['/assets/images/og-image.jpg'],
  },
  icons: {
    icon: '/favicon.svg',
    shortcut: '/favicon.svg',
    apple: '/apple-touch-icon.png',
  },
  manifest: '/manifest.json',
};

export const viewport = {
  themeColor: '#191919',
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body className="antialiased">
        <AuthProvider>
          <StoreProvider>
            <CartProvider>
              <QueryProvider>
                {children}
              </QueryProvider>
            </CartProvider>
          </StoreProvider>
        </AuthProvider>
      </body>
    </html>
  );
}
