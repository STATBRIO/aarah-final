import { API_URL } from '@/lib/api';
import { extractProducts, toUiProduct } from '@/lib/productAdapter';
import { fetchStorefrontBannersForPosition, pickFirstBannerWithImageUrl } from '@/lib/storefrontBanners';
import type { Metadata } from 'next';
import ProductListingClient from '@/components/sections/ProductListingClient';
import type { Product } from '@/components/ui/ProductCard';

export const revalidate = 0;

export const metadata: Metadata = {
  title: 'All Products | AARAH',
  description: 'Shop our entire collection of premium maternity and nursing wear.',
};

async function getPageData() {
  try {
    const [res, bannerList] = await Promise.all([
      fetch(`${API_URL}/api/storefront/products?page=0&pageSize=1000`, { cache: 'no-store' }),
      fetchStorefrontBannersForPosition('shop_all').catch(() => [])
    ]);
    const data = res.ok ? await res.json() : { products: [] as Product[], total: 0 };
    const apiProducts = extractProducts(data);
    const banner = pickFirstBannerWithImageUrl(bannerList);
    
    return {
      products: apiProducts.map(toUiProduct) as Product[],
      total: apiProducts.length,
      banner: banner || undefined,
    };
  } catch {
    return { products: [] as Product[], total: 0, banner: undefined };
  }
}

export default async function ShopPage() {
  const { products, total, banner } = await getPageData();

  return (
    <ProductListingClient
      defaultSort="newest"
      initialProducts={products}
      initialTotal={total}
      title="All Products"
      banner={banner}
    />
  );
}
