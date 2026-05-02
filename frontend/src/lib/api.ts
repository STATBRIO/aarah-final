// Single source of truth for the backend API URL.
// Import this instead of re-declaring `const API_URL` in every file.
//
// Usage:
//   import { API_URL } from '@/lib/api';

// NOTE: If you change NEXT_PUBLIC_API_URL in .env.local, restart the Next.js dev server.
const configuredApiUrl = (process.env.NEXT_PUBLIC_API_URL || '').replace(/\/$/, '');

if (!configuredApiUrl && typeof window === 'undefined') {
  // During build/SSR, log a warning instead of crashing.
  // This allows static generation to proceed even if env vars aren't injected yet.
  console.warn(
    '[AARAH] NEXT_PUBLIC_API_URL is not set during build. ' +
    'Using default: http://localhost:8081'
  );
} else if (!configuredApiUrl) {
  // Client-side: warn loudly.
  console.error(
    '[AARAH] NEXT_PUBLIC_API_URL is not set — API calls will fail. ' +
    'Check your environment configuration.'
  );
}

// Frontend must call Spring Boot backend directly.
export const API_URL = configuredApiUrl || 'http://localhost:8081';
