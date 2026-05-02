// Single source of truth for the backend API URL.
// Import this instead of re-declaring `const API_URL` in every file.
//
// Usage:
//   import { API_URL } from '@/lib/api';

// NOTE: If you change NEXT_PUBLIC_API_URL in .env.local, restart the Next.js dev server.
const configuredApiUrl = (process.env.NEXT_PUBLIC_API_URL || '').replace(/\/$/, '');

if (!configuredApiUrl) {
  // Server-side: crash fast so a misconfigured deployment is caught immediately.
  // Client-side: warn loudly (can't throw without crashing the UI).
  if (typeof window === 'undefined') {
    throw new Error(
      '[AARAH] NEXT_PUBLIC_API_URL is not set. ' +
      'Add it to your .env.local (dev) or deployment environment variables (prod).'
    );
  } else {
    console.error(
      '[AARAH] NEXT_PUBLIC_API_URL is not set — API calls will fail. ' +
      'Check your environment configuration.'
    );
  }
}

// Frontend must call Spring Boot backend directly.
export const API_URL = configuredApiUrl || 'http://localhost:8081';
