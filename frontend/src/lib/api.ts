// Single source of truth for the backend API URL.
const configuredApiUrl = (process.env.NEXT_PUBLIC_API_URL || '').replace(/\/$/, '');

// Guaranteed fallback for build time and local dev
export const API_URL = configuredApiUrl || 'http://localhost:8081';

if (!configuredApiUrl) {
  if (typeof window !== 'undefined') {
    console.warn('[AARAH] NEXT_PUBLIC_API_URL is not set, using default: ' + API_URL);
  }
}
