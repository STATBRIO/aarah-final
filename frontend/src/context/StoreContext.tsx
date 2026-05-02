'use client';

import { createContext, useContext, useEffect, useState } from 'react';
import { API_URL } from '@/lib/api';

interface StoreSettings {
  storeName: string;
  email: string;
  phone: string;
  address: string;
  currency: string;
  instagramUrl: string;
  instagramHandle: string;
  facebookUrl?: string;
  youtubeUrl?: string;
  
  // CMS Content
  storyKicker?: string;
  storyTitle?: string;
  storyDescription?: string;
  storyImageUrl?: string;
  selectedStoryVideoId?: string;
  quoteText?: string;
  quoteAuthor?: string;
}

interface StoreContextType {
  settings: StoreSettings;
  loading: boolean;
}

const defaults: StoreSettings = {
  storeName: 'AARAH',
  email: 'support@aarah.in',
  phone: '',
  address: '',
  currency: 'INR',
  instagramUrl: 'https://instagram.com',
  instagramHandle: '@aarah',
};

const StoreContext = createContext<StoreContextType>({ settings: defaults, loading: true });

export function StoreProvider({ children }: { children: React.ReactNode }) {
  const [settings, setSettings] = useState<StoreSettings>(defaults);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetch(`${API_URL}/api/storefront/settings`, { next: { revalidate: 3600 } })
      .then(r => r.ok ? r.json() : null)
      .then(raw => {
        // 1. Unwrap ApiResponse envelope
        // raw = { success: true, message: "Success", data: { settings: { ... } } }
        const payload = raw?.data ?? raw;
        
        // 2. Extract settings map from SiteSettingsMapResponse
        // payload = { settings: { ... } }
        const s = payload?.settings || payload;

        if (s && typeof s === 'object') {
          setSettings({
            storeName: s.storeName || defaults.storeName,
            email: s.email || defaults.email,
            phone: s.phone || defaults.phone,
            address: s.address || defaults.address,
            currency: s.currency || defaults.currency,
            instagramUrl: s.instagramUrl || s.instagram || defaults.instagramUrl,
            instagramHandle: s.instagramHandle || defaults.instagramHandle,
            facebookUrl: s.facebook,
            youtubeUrl: s.youtube,
            
            storyKicker: s.storyKicker,
            storyTitle: s.storyTitle,
            storyDescription: s.storyDescription,
            storyImageUrl: s.storyImageUrl,
            selectedStoryVideoId: s.selectedStoryVideoId,
            quoteText: s.quoteText,
            quoteAuthor: s.quoteAuthor,
          });
        }
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  return (
    <StoreContext.Provider value={{ settings, loading }}>
      {children}
    </StoreContext.Provider>
  );
}

export function useStoreSettings() {
  return useContext(StoreContext);
}
