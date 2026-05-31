import { API_URL } from '@/lib/api';

const STORAGE_KEY_PATTERN = /^aarah\/[a-zA-Z0-9][a-zA-Z0-9/_\\.-]+$/;

const MEDIA_API_PREFIXES = ['/api/storefront/media/', '/api/admin/media/'];

/** Default storefront placeholder served from /public. */
export const STOREFRONT_IMAGE_PLACEHOLDER = '/assets/images/fabric-placeholder.jpg';

export interface ResolveNextImageOptions {
  /** Returned when raw is empty, invalid, or an unresolved storage key. */
  fallback?: string;
  /** ProductImage row id — used to build /api/storefront/media/products/{id} for storage keys. */
  productImageId?: string | number | null;
}

export function isStorageKey(value?: string | null): boolean {
  if (!value) return false;
  return STORAGE_KEY_PATTERN.test(String(value).trim());
}

export function isRenderableMediaPath(value?: string | null): boolean {
  if (!value) return false;

  const trimmed = String(value).trim();
  if (!trimmed) return false;

  if (trimmed.startsWith('http://') || trimmed.startsWith('https://')) return true;
  if (trimmed.startsWith('/assets/')) return true;
  if (trimmed.startsWith('/uploads/') || trimmed.startsWith('uploads/')) return true;

  return MEDIA_API_PREFIXES.some((prefix) => trimmed.startsWith(prefix));
}

export function toAbsoluteBackendUrl(path: string): string {
  const trimmed = path.trim();
  if (!trimmed) return '';

  if (trimmed.startsWith('http://') || trimmed.startsWith('https://')) return trimmed;

  const base = API_URL.replace(/\/$/, '');
  const normalized = trimmed.startsWith('/') ? trimmed : `/${trimmed}`;

  return base ? `${base}${normalized}` : normalized;
}

function isInvalidSentinel(value: string): boolean {
  const lower = value.toLowerCase();
  return lower === 'null' || lower === 'undefined';
}

function resolveStorefrontMediaByImageId(productImageId?: string | number | null): string {
  if (productImageId == null || !String(productImageId).match(/^\d+$/)) return '';
  return toAbsoluteBackendUrl(`/api/storefront/media/products/${productImageId}`);
}

/**
 * Converts backend media API paths and legacy uploads to absolute browser URLs.
 * Never returns raw storage keys or bare object paths.
 */
export function resolveMediaUrl(raw?: string | null): string {
  if (raw == null) return '';

  const url = String(raw).trim();
  if (!url || isInvalidSentinel(url)) return '';

  if (isStorageKey(url)) return '';

  if (url.startsWith('http://') || url.startsWith('https://')) return url;

  if (url.startsWith('/assets/')) return url;

  if (MEDIA_API_PREFIXES.some((prefix) => url.startsWith(prefix))) {
    return toAbsoluteBackendUrl(url);
  }

  if (url.startsWith('/uploads/') || url.startsWith('uploads/')) {
    return toAbsoluteBackendUrl(url.startsWith('/') ? url : `/${url}`);
  }

  if (url.startsWith('/')) return toAbsoluteBackendUrl(url);

  return '';
}

/**
 * Normalizes any raw media reference into a value safe for next/image `src`.
 *
 * - Absolute URLs and /assets/* pass through (backend paths become absolute).
 * - Storage keys resolve via productImageId when provided; otherwise fallback.
 * - Bare relative paths (e.g. aarah/product/...) never reach next/image.
 */
export function resolveNextImageSrc(
  raw?: string | null,
  options: ResolveNextImageOptions = {},
): string {
  const fallback = options.fallback ?? STOREFRONT_IMAGE_PLACEHOLDER;
  const url = String(raw ?? '').trim();

  if (!url || isInvalidSentinel(url)) return fallback;

  if (url.startsWith('http://') || url.startsWith('https://')) return url;

  if (url.startsWith('/assets/')) return url;

  if (MEDIA_API_PREFIXES.some((prefix) => url.startsWith(prefix))) {
    return toAbsoluteBackendUrl(url) || fallback;
  }

  if (url.startsWith('/uploads/') || url.startsWith('uploads/')) {
    return toAbsoluteBackendUrl(url.startsWith('/') ? url : `/${url}`) || fallback;
  }

  if (isStorageKey(url)) {
    const viaImageId = resolveStorefrontMediaByImageId(options.productImageId);
    return viaImageId || fallback;
  }

  if (url.startsWith('/')) {
    return toAbsoluteBackendUrl(url) || fallback;
  }

  return fallback;
}

/** True when src is a local /public asset (skip remote optimizer). */
export function isLocalNextImageAsset(src: string): boolean {
  return src.startsWith('/assets/');
}

export function shouldUnoptimizeNextImage(src: string): boolean {
  return isLocalNextImageAsset(src);
}

export function resolveAdminProductImage(image: {
  id?: string | number | null;
  imageUrl?: string | null;
  mediaUrl?: string | null;
  url?: string | null;
  storageKey?: string | null;
}): string {
  const mediaUrl = image.mediaUrl ?? image.url;

  if (mediaUrl && !isStorageKey(mediaUrl)) {
    const resolved = resolveMediaUrl(mediaUrl);
    if (resolved) return resolved;
  }

  const id = image.id;
  if (id != null && String(id).match(/^\d+$/)) {
    return resolveMediaUrl(`/api/storefront/media/products/${id}`);
  }

  return resolveNextImageSrc(image.imageUrl ?? image.url ?? '', { productImageId: image.id });
}

export function extractPersistedMediaReference(image: {
  storageKey?: string | null;
  imageUrl?: string | null;
  url?: string | null;
}): string {
  return String(image.storageKey ?? image.imageUrl ?? image.url ?? '').trim();
}
