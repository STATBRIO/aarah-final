'use client';

import React, { createContext, useContext, useState, useEffect, useCallback, useMemo, useRef } from 'react';
import { API_URL } from '@/lib/api';
import { resolveNextImageSrc } from '@/lib/mediaUrl';
import { useAuth } from '@/context/AuthContext';
import { authFetch, isExpectedAuthFailure, safeJson, unwrapApiResponse } from '@/lib/integrationAdapters';
import {
  mapApiAddressToFrontend,
  mapFrontendToAddressRequest,
  normalizeAddressList,
  type FrontendAddressInput,
} from '@/lib/addressMapping';
import type { Address, CartItem } from '@/types';

interface CartContextType {
  isCartOpen: boolean;
  openCart: () => void;
  closeCart: () => void;

  cartItems: CartItem[];
  addToCart: (item: CartItem, silent?: boolean) => void;
  removeFromCart: (id: string, size: string) => void;
  updateQuantity: (id: string, size: string, change: number) => void;
  clearCart: () => void;
  cartCount: number;
  cartTotal: number;

  addresses: Address[];
  addAddress: (addr: FrontendAddressInput) => Promise<Address>;
  editAddress: (id: number, addr: Omit<Address, 'id'>) => void;
  removeAddress: (id: number) => void;
  syncAddresses: () => Promise<Address[]>;

  favorites: string[];
  toggleFavorite: (id: string | number) => void;
  syncFavorites: () => Promise<void>;
}

const CartContext = createContext<CartContextType | undefined>(undefined);
function resolveCartImage(rawImage?: unknown, rawThumbnailImage?: unknown): string {
  const pick = (typeof rawImage === 'string' && rawImage.trim())
    ? rawImage.trim()
    : (typeof rawThumbnailImage === 'string' ? rawThumbnailImage.trim() : '');

  return resolveNextImageSrc(pick);
}

function normalizeCartItem(raw: any): CartItem {
  const image = resolveCartImage(raw?.image, raw?.thumbnailImage);
  const slug = typeof raw?.slug === 'string' ? raw.slug : (typeof raw?.productSlug === 'string' ? raw.productSlug : undefined);


  return {
    id: String(raw?.id ?? ''),
    variantId: raw?.variantId != null ? String(raw.variantId) : undefined,
    slug,
    productSlug: slug,
    sku: typeof raw?.sku === 'string' ? raw.sku : undefined,
    name: String(raw?.name ?? ''),
    size: String(raw?.size ?? ''),
    price: Number(raw?.price ?? 0),
    originalPrice: raw?.originalPrice != null ? Number(raw.originalPrice) : undefined,
    image,
    quantity: Math.max(1, Number(raw?.quantity ?? 1)),
  };
}

export function CartProvider({ children }: { children: React.ReactNode }) {
  const { currentUser, isHydrated, authState } = useAuth();
  const resolvedUserId = currentUser?.customerId ? String(currentUser.customerId) : null;
  const CART_KEY = resolvedUserId ? `aarah_cart_${resolvedUserId}` : 'aarah_cart_guest';
  const ADDRESS_KEY = resolvedUserId ? `aarah_addresses_${resolvedUserId}` : 'aarah_addresses_guest';

  const syncFavoritesRef = useRef(false);
  const syncAddressesRef = useRef(false);
  const isSyncingCartRef = useRef(false);
  const lastSyncedSignatureRef = useRef<string>('');

  const [isMounted, setIsMounted] = useState(false);
  const [isStorageReady, setIsStorageReady] = useState(false);
  const [isCartOpen, setIsCartOpen] = useState(false);
  const [cartItems, setCartItems] = useState<CartItem[]>([]);
  const [addresses, setAddresses] = useState<Address[]>([]);
  const [favorites, setFavorites] = useState<string[]>([]);

  useEffect(() => {
    setIsMounted(true);
  }, []);

  useEffect(() => {
    if (authState !== 'authenticated') {
      syncAddressesRef.current = false;
      syncFavoritesRef.current = false;
    }
  }, [authState]);

  useEffect(() => {
    if (!isMounted) return;
    setIsStorageReady(false);

    let guestItems: CartItem[] = [];
    let guestAddrs: Address[] = [];
    let guestFavs: string[] = [];

    try {
      const guestCartStr = localStorage.getItem('aarah_cart_guest');
      if (guestCartStr) {
        const parsed = JSON.parse(guestCartStr);
        guestItems = Array.isArray(parsed) ? parsed.map(normalizeCartItem) : [];
      }
      const guestAddrStr = localStorage.getItem('aarah_addresses_guest');
      if (guestAddrStr) guestAddrs = JSON.parse(guestAddrStr);

      const guestFavsStr = localStorage.getItem('aarah_favorites');
      if (guestFavsStr) guestFavs = JSON.parse(guestFavsStr).map((id: unknown) => String(id));
    } catch {
      // ignore
    }

    setCartItems([]);
    setAddresses([]);
    syncAddressesRef.current = false;
    syncFavoritesRef.current = false;
    isSyncingCartRef.current = false;
    lastSyncedSignatureRef.current = '';

    try {
      const savedCart = localStorage.getItem(CART_KEY);
      const savedAddresses = localStorage.getItem(ADDRESS_KEY);
      const savedFavorites = localStorage.getItem('aarah_favorites');

      let currentItems: CartItem[] = [];
      if (savedCart) {
        const parsed = JSON.parse(savedCart);
        currentItems = Array.isArray(parsed) ? parsed.map(normalizeCartItem) : [];
      }

      let currentAddrs: Address[] = [];
      if (savedAddresses) currentAddrs = JSON.parse(savedAddresses);

      let currentFavs: string[] = [];
      if (savedFavorites) currentFavs = JSON.parse(savedFavorites).map((id: unknown) => String(id));

      if (resolvedUserId) {
        const mergedItems = [...currentItems];
        guestItems.forEach(gi => {
          const ex = mergedItems.find(ci => String(ci.id) === String(gi.id) && ci.size === gi.size);
          if (ex) {
            ex.quantity += gi.quantity;
          } else {
            mergedItems.push(gi);
          }
        });
        setCartItems(mergedItems);

        const mergedAddrs = [...currentAddrs];
        guestAddrs.forEach(ga => {
          if (!mergedAddrs.some(ca => (ca as any).addressLine1 === (ga as any).addressLine1 && (ca as any).pincode === (ga as any).pincode)) {
            mergedAddrs.push(ga);
          }
        });
        setAddresses(mergedAddrs);

        const mergedFavs = Array.from(new Set([...currentFavs, ...guestFavs]));
        setFavorites(mergedFavs);

        localStorage.removeItem('aarah_cart_guest');
        localStorage.removeItem('aarah_addresses_guest');

        if (mergedFavs.length > 0) {
          mergedFavs.forEach((favId) => {
            authFetch(`${API_URL}/api/storefront/favorites`, {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ productId: Number(favId) }),
            }).catch(() => {});
          });
        }
      } else {
        setCartItems(currentItems);
        setAddresses(currentAddrs);
        setFavorites(currentFavs);
      }
    } catch {
      // ignore
    } finally {
      setIsStorageReady(true);
    }
  }, [isMounted, resolvedUserId, CART_KEY, ADDRESS_KEY]);

  useEffect(() => {
    if (!isMounted || !isStorageReady) return;
    localStorage.setItem(CART_KEY, JSON.stringify(cartItems));
    localStorage.setItem(ADDRESS_KEY, JSON.stringify(addresses));
    localStorage.setItem('aarah_favorites', JSON.stringify(favorites));
  }, [cartItems, addresses, favorites, isMounted, isStorageReady, CART_KEY, ADDRESS_KEY]);

  useEffect(() => {
    if (!isMounted || !isStorageReady || !isHydrated || authState !== 'authenticated') return;
    if (!currentUser?.customerId) return;

    const sync = async () => {
      const signature = JSON.stringify(cartItems.map((i) => ({
        id: i.id,
        variantId: i.variantId,
        quantity: i.quantity,
      })));
      if (isSyncingCartRef.current || signature === lastSyncedSignatureRef.current) {
        return;
      }
      isSyncingCartRef.current = true;
      try {
        const res = await authFetch(`${API_URL}/api/storefront/cart`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ items: cartItems }),
        });
        if (!res.ok) return;

        const payload = await safeJson<any>(res, {});
        const data = unwrapApiResponse<any>(payload);
        const serverItemsRaw = Array.isArray(data?.items) ? data.items : [];
        if (serverItemsRaw.length === 0) return;

        const normalizedServerItems = serverItemsRaw.map((raw: any) => normalizeCartItem({
          id: raw?.productId ?? raw?.id,
          variantId: raw?.variantId,
          productSlug: raw?.productSlug,
          slug: raw?.productSlug,
          name: raw?.productName ?? raw?.name,
          size: raw?.size,
          price: raw?.price,
          quantity: raw?.quantity,
          image: raw?.image ?? raw?.thumbnailImage,
          thumbnailImage: raw?.thumbnailImage,
        }));

        setCartItems((prev) => {
          const prevKey = JSON.stringify(prev);
          const nextKey = JSON.stringify(normalizedServerItems);
          return prevKey === nextKey ? prev : normalizedServerItems;
        });
        lastSyncedSignatureRef.current = signature;
      } catch {
        // Cart sync failed — will retry on next change
      } finally {
        isSyncingCartRef.current = false;
      }
    };

    const timer = setTimeout(sync, 5000);
    return () => clearTimeout(timer);
  }, [cartItems, authState, currentUser, isMounted, isHydrated, isStorageReady]);

  const doSyncFavorites = useCallback(async () => {
    if (!isHydrated || authState !== 'authenticated' || !currentUser?.customerId) return;

    try {
      const res = await authFetch(`${API_URL}/api/storefront/wishlist`);
      if (res.ok) {
        const payload = await safeJson<any>(res, {});
        const data = unwrapApiResponse<any>(payload);
        const wishlist = Array.isArray(data?.wishlist) ? data.wishlist : (Array.isArray(data) ? data.map((w: any) => String(w.productId ?? w.id)) : []);
        setFavorites(wishlist);
        localStorage.setItem('aarah_favorites', JSON.stringify(wishlist));
      }
    } catch {
      // Failed to sync favorites
    }
  }, [authState, currentUser, isHydrated]);

  useEffect(() => {
    if (!isHydrated || authState !== 'authenticated' || !currentUser?.customerId) return;
    if (syncFavoritesRef.current) return;
    syncFavoritesRef.current = true;
    void doSyncFavorites().catch(() => {});
  }, [authState, currentUser, doSyncFavorites, isHydrated]);

  const doSyncAddresses = useCallback(async (): Promise<Address[]> => {
    if (!isHydrated || authState !== 'authenticated' || !currentUser?.customerId) {
      return [];
    }

    try {
      const res = await authFetch(`${API_URL}/api/user/addresses`);
      if (isExpectedAuthFailure(res.status)) {
        return [];
      }
      if (!res.ok) {
        return [];
      }
      const payload = await safeJson<unknown>(res, []);
      const unwrapped = unwrapApiResponse(payload);
      const dbAddresses = normalizeAddressList(unwrapped ?? payload);
      setAddresses(dbAddresses);
      return dbAddresses;
    } catch {
      return [];
    }
  }, [authState, currentUser, isHydrated]);

  useEffect(() => {
    if (!isHydrated || authState !== 'authenticated' || !currentUser?.customerId) return;
    if (syncAddressesRef.current) return;
    syncAddressesRef.current = true;
    void doSyncAddresses().catch(() => {});
  }, [authState, currentUser, doSyncAddresses, isHydrated]);

  const addAddress = useCallback(async (newAddr: FrontendAddressInput): Promise<Address> => {
    if (isHydrated && authState === 'authenticated' && currentUser?.customerId) {
      const body = mapFrontendToAddressRequest(newAddr);
      const res = await authFetch(`${API_URL}/api/user/addresses`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      });

      if (!res.ok) {
        const errBody = await safeJson<{ message?: string }>(res, {});
        throw new Error(errBody?.message || 'Failed to save address. Please check your details and try again.');
      }

      const payload = await safeJson<unknown>(res, {});
      const raw = unwrapApiResponse<Record<string, unknown>>(payload) ?? (payload as Record<string, unknown>);
      const saved = mapApiAddressToFrontend(raw);
      if (!Number.isFinite(saved.id) || saved.id <= 0) {
        throw new Error('Address was saved but no valid id was returned from the server.');
      }

      setAddresses(prev => {
        const next = [...prev.filter(a => Number(a.id) !== saved.id), saved];
        localStorage.setItem(ADDRESS_KEY, JSON.stringify(next));
        return next;
      });
      return saved;
    }

    const localId = Date.now();
    const localAddress: Address = {
      id: localId,
      name: newAddr.name ?? '',
      address: newAddr.address ?? newAddr.addressLine1 ?? '',
      city: newAddr.city ?? '',
      state: newAddr.state,
      postalCode: newAddr.postalCode ?? '',
      phone: newAddr.phone ?? '',
      email: newAddr.email,
    };
    setAddresses(prev => {
      const next = [...prev, localAddress];
      localStorage.setItem(ADDRESS_KEY, JSON.stringify(next));
      return next;
    });
    return localAddress;
  }, [authState, currentUser, isHydrated, ADDRESS_KEY]);

  const editAddress = useCallback((id: number, updatedAddr: Omit<Address, 'id'>) => {
    setAddresses(prev => prev.map(a => (a.id === id ? { ...updatedAddr, id } : a)));
  }, []);

  const removeAddress = useCallback((id: number) => {
    setAddresses(prev => prev.filter(a => a.id !== id));
  }, []);

  const openCart = useCallback(() => setIsCartOpen(true), []);
  const closeCart = useCallback(() => setIsCartOpen(false), []);

  const addToCart = useCallback((newItem: CartItem, silent = false) => {
    const safeNewItem = normalizeCartItem(newItem);
    setCartItems(prev => {
      const existing = prev.find(
        i => String(i.id) === String(safeNewItem.id) && i.size === safeNewItem.size,
      );
      if (existing) {
        return prev.map(i =>
          String(i.id) === String(safeNewItem.id) && i.size === safeNewItem.size
            ? { ...i, quantity: i.quantity + safeNewItem.quantity }
            : i,
        );
      }
      return [...prev, safeNewItem];
    });
    if (!silent) setIsCartOpen(true);
  }, []);

  const removeFromCart = useCallback((id: string, size: string) => {
    setCartItems(prev =>
      prev.filter(i => !(String(i.id) === String(id) && i.size === size)),
    );
  }, []);

  const updateQuantity = useCallback((id: string, size: string, change: number) => {
    setCartItems(prev =>
      prev.map(i =>
        String(i.id) === String(id) && i.size === size
          ? { ...i, quantity: Math.max(1, i.quantity + change) }
          : i,
      ),
    );
  }, []);

  const clearCart = useCallback(() => setCartItems([]), []);

  const toggleFavorite = useCallback(async (id: string | number) => {
    const sid = String(id);
    const isFavorited = favorites.includes(sid);
    const previous = favorites;
    const updated = isFavorited ? previous.filter((f) => f !== sid) : [...previous, sid];

    setFavorites(updated);

    if (isHydrated && authState === 'authenticated' && currentUser?.customerId) {
      // Admins and exact Users can both hit the API
      try {
        const res = isFavorited
          ? await authFetch(`${API_URL}/api/storefront/favorites/${sid}`, {
              method: 'DELETE',
            })
          : await authFetch(`${API_URL}/api/storefront/favorites`, {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ productId: Number(sid) }),
            });
        const responsePayload = await safeJson<any>(res, null);
        if (!res.ok) {
          console.log('Wishlist sync failed: non-OK response');
        }
        localStorage.setItem('aarah_favorites', JSON.stringify(updated));
      } catch {
        // Failed to sync wishlist, but retain optimistic update locally
        localStorage.setItem('aarah_favorites', JSON.stringify(updated));
      }
    } else {
      localStorage.setItem('aarah_favorites', JSON.stringify(updated));
    }
  }, [favorites, authState, currentUser, isHydrated]);

  const cartCount = useMemo(
    () => cartItems.reduce((t, i) => t + i.quantity, 0),
    [cartItems],
  );
  const cartTotal = useMemo(
    () => cartItems.reduce((t, i) => t + i.price * i.quantity, 0),
    [cartItems],
  );

  const syncFavorites = useCallback(async () => {
    if (isHydrated && authState === 'authenticated' && currentUser?.customerId) {
      await doSyncFavorites();
    }
  }, [authState, currentUser, doSyncFavorites, isHydrated]);

  const value = useMemo(
    () => ({
      isCartOpen, openCart, closeCart,
      cartItems, addToCart, removeFromCart, updateQuantity, clearCart, cartCount, cartTotal,
      addresses, addAddress, editAddress, removeAddress, syncAddresses: doSyncAddresses,
      favorites, toggleFavorite, syncFavorites,
    }),
    [
      isCartOpen, openCart, closeCart,
      cartItems, addToCart, removeFromCart, updateQuantity, clearCart, cartCount, cartTotal,
      addresses, addAddress, editAddress, removeAddress, doSyncAddresses,
      favorites, toggleFavorite, syncFavorites,
    ],
  );

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}

export function useCart() {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error('useCart must be used within a CartProvider');
  return ctx;
}

export type { Address, CartItem };
