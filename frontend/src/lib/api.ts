// Single source of truth for the backend API URL (origin only, no trailing slash).
const configuredApiUrl = (process.env.NEXT_PUBLIC_API_URL || '').replace(/\/$/, '');

// Guaranteed fallback for build time and local dev
export const API_URL = configuredApiUrl;

/**
 * Builds a backend URL without duplicating `/api` when NEXT_PUBLIC_API_URL already ends with `/api`.
 */
export function buildApiUrl(path: string): string {
  const base = API_URL.replace(/\/$/, '');
  let normalized = path.startsWith('/') ? path : `/${path}`;
  if (base.endsWith('/api') && normalized.startsWith('/api/')) {
    normalized = normalized.slice(4);
  } else if (base.endsWith('/api') && normalized === '/api') {
    normalized = '';
  }
  return `${base}${normalized}`;
}

if (!configuredApiUrl) {
  if (typeof window !== 'undefined') {
    console.warn('[AARAH] NEXT_PUBLIC_API_URL is not set, using default: ' + API_URL);
  }
}
