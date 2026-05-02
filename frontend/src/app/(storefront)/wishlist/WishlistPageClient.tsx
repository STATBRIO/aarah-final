'use client';

import { useEffect, useState } from 'react';
import WishlistClient from './WishlistClient';
import { API_URL } from '@/lib/api';
import { authFetch, safeJson, unwrapApiResponse, extractList } from '@/lib/integrationAdapters';
import { useCart } from '@/context/CartContext';
import { useAuth } from '@/context/AuthContext';

async function fetchWishlistRows(): Promise<any[]> {
  const res = await authFetch(`${API_URL}/api/storefront/wishlist`, { cache: 'no-store' });
  if (!res.ok) return [];
  const payload = await safeJson<any>(res, []);
  const data = unwrapApiResponse<any>(payload);
  return Array.isArray(data) ? data : [];
}

function mapToProductInterface(p: any) {
  const rawImage = p.imageUrl || (p.images && p.images.length > 0 ? p.images[0].imageUrl : '');
  const image = typeof rawImage === 'string' && rawImage.startsWith('/uploads/')
    ? `${API_URL}${rawImage}`
    : (rawImage || '/assets/images/fabric-placeholder.jpg');

  const mappedImages = (p.images || []).map((img: any) => {
    const iUrl = img.imageUrl?.startsWith('/uploads/') ? `${API_URL}${img.imageUrl}` : img.imageUrl;
    return { url: iUrl, isPrimary: img.isPrimary };
  });
  if (mappedImages.length === 0) {
    mappedImages.push({ url: image, isPrimary: true });
  }

  return {
    ...p,
    id: String(p.id),
    name: String(p.name ?? 'Product'),
    slug: String(p.slug ?? ''),
    price: Number(p.price ?? 0),
    mrp: Number(p.mrp ?? p.price ?? 0),
    image,
    images: mappedImages,
    variants: p.variants || [],
    stock: Number(p.totalStock ?? p.stock ?? 0),
  };
}

export default function WishlistPageClient() {
  const [wishlistProducts, setWishlistProducts] = useState<any[]>([]);
  const { favorites } = useCart();
  const { isAuthenticated } = useAuth();

  useEffect(() => {
    let mounted = true;

    const load = async () => {
      if (favorites.length === 0) {
        if (mounted) setWishlistProducts([]);
        return;
      }
      try {
        const res = await fetch(`${API_URL}/api/storefront/products?pageSize=100`, { cache: 'no-store' });
        if (!res.ok) return;
        const payload = await safeJson<any>(res, {});
        const data = unwrapApiResponse<any>(payload);
        const allProducts = extractList<any>(data);
        
        if (!mounted) return;
        const mappedWishlistDocs = allProducts
          .filter((p: any) => favorites.includes(String(p.id)))
          .map(mapToProductInterface);
          
        setWishlistProducts(mappedWishlistDocs);
      } catch {
        // Fallback
      }
    };

    load();
    return () => {
      mounted = false;
    };
  }, [favorites]);

  return <WishlistClient wishlistProducts={wishlistProducts} />;
}

