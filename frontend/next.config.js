/**
 * Image remote hostnames allowed for next/image optimization.
 *
 * Optional env (comma-separated hostnames, no protocol):
 *   NEXT_PUBLIC_IMAGE_REMOTE_HOSTS=cdn.example.com,assets.example.com
 *
 * Optional single CDN hostname:
 *   NEXT_PUBLIC_ASSETS_CDN_HOST=cdn.example.com
 *
 * NEXT_PUBLIC_API_URL is parsed automatically for legacy /uploads/** on Railway/local API hosts.
 */

const STATIC_REMOTE_PATTERNS = [
  // S3-compatible object storage (production uploads)
  { protocol: 'https', hostname: 't3.storageapi.dev', pathname: '/**' },
  { protocol: 'https', hostname: '*.storageapi.dev', pathname: '/**' },

  // Local backend uploads (dev)
  {
    protocol: 'http',
    hostname: 'localhost',
    port: '8080',
    pathname: '/uploads/**',
  },
  {
    protocol: 'http',
    hostname: '127.0.0.1',
    port: '8080',
    pathname: '/uploads/**',
  },

  // Railway backend legacy /uploads/* (before or during S3 migration)
  { protocol: 'https', hostname: '*.up.railway.app', pathname: '/uploads/**' },

  // Third-party placeholders used in admin / seed content
  { protocol: 'https', hostname: '*.supabase.co', pathname: '/**' },
  { protocol: 'https', hostname: '*.supabase.in', pathname: '/**' },
  { protocol: 'https', hostname: 'images.unsplash.com', pathname: '/**' },
  { protocol: 'https', hostname: 'picsum.photos', pathname: '/**' },
];

function patternForHostname(hostname, pathname = '/**') {
  if (!hostname) return null;
  const trimmed = hostname.trim().replace(/^https?:\/\//, '').replace(/\/.*$/, '');
  if (!trimmed) return null;
  return { protocol: 'https', hostname: trimmed, pathname };
}

function patternsFromEnvList(raw) {
  if (!raw) return [];
  return raw
    .split(',')
    .map((entry) => patternForHostname(entry))
    .filter(Boolean);
}

function patternFromApiUrl(apiUrl) {
  if (!apiUrl) return [];
  try {
    const parsed = new URL(apiUrl);
    const protocol = parsed.protocol.replace(':', '');
    if (protocol !== 'http' && protocol !== 'https') return [];
    const common = {
      protocol,
      hostname: parsed.hostname,
      ...(parsed.port ? { port: parsed.port } : {}),
    };
    return [
      { ...common, pathname: '/uploads/**' },
      { ...common, pathname: '/api/storefront/media/**' },
      { ...common, pathname: '/api/admin/media/**' },
    ];
  } catch {
    return [];
  }
}

function buildRemotePatterns() {
  const patterns = [...STATIC_REMOTE_PATTERNS];

  const cdnHost = process.env.NEXT_PUBLIC_ASSETS_CDN_HOST;
  const cdnPattern = patternForHostname(cdnHost);
  if (cdnPattern) patterns.push(cdnPattern);

  patterns.push(...patternsFromEnvList(process.env.NEXT_PUBLIC_IMAGE_REMOTE_HOSTS));

  const apiPatterns = patternFromApiUrl(process.env.NEXT_PUBLIC_API_URL);
  patterns.push(...apiPatterns);

  return patterns;
}

/** @type {import('next').NextConfig} */
const nextConfig = {
  images: {
    // Required so next/image optimizer can fetch from http://localhost:8080 (loopback).
    dangerouslyAllowLocalIP: true,
    remotePatterns: buildRemotePatterns(),
  },
};

module.exports = nextConfig;
