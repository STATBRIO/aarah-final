'use client';

import { useEffect, useState } from 'react';
import { fetchAdminPreviewUrl } from '@/lib/uploadImage';
import { isStorageKey, resolveMediaUrl } from '@/lib/mediaUrl';

type AdminMediaImageProps = {
  src?: string | null;
  alt: string;
  className?: string;
};

/**
 * Renders admin media from storage keys, signed preview URLs, or legacy paths.
 */
export default function AdminMediaImage({ src, alt, className }: AdminMediaImageProps) {
  const [resolved, setResolved] = useState('');

  useEffect(() => {
    let cancelled = false;

    async function resolve() {
      if (!src) {
        setResolved('');
        return;
      }
      const trimmed = String(src).trim();
      if (!trimmed) {
        setResolved('');
        return;
      }
      if (isStorageKey(trimmed)) {
        const preview = await fetchAdminPreviewUrl(trimmed);
        if (!cancelled) setResolved(preview);
        return;
      }
      if (!cancelled) setResolved(resolveMediaUrl(trimmed));
    }

    resolve();
    return () => {
      cancelled = true;
    };
  }, [src]);

  if (!resolved) return null;
  return <img src={resolved} alt={alt} className={className} />;
}
