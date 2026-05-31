import { API_URL } from '@/lib/api';
import { authFetch } from '@/lib/integrationAdapters';
import { isStorageKey, resolveMediaUrl, toAbsoluteBackendUrl } from '@/lib/mediaUrl';

export interface MediaUploadResult {
  storageKey: string;
  mediaUrl: string;
  previewUrl: string;
}

/**
 * Uploads a file and returns internal storage key plus browser-renderable media URLs.
 */
export async function uploadImage(
  file: File,
  context: 'product' | 'banner' | 'banners' | 'category' | 'instagram' | 'general' | 'videos' = 'general'
): Promise<MediaUploadResult | null> {
  try {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('context', context);

    const res = await authFetch(`${API_URL}/api/admin/upload`, {
      method: 'POST',
      body: formData,
    });

    if (!res.ok) {
      return null;
    }

    const data = await res.json();
    const payload = data?.data;
    const storageKey = String(payload?.storageKey ?? '').trim();
    const mediaPath = String(payload?.mediaUrl ?? payload?.previewUrl ?? '').trim();

    if (!data?.success || !storageKey || !mediaPath) {
      throw new Error('Upload failed');
    }

    const absoluteMediaUrl = resolveMediaUrl(mediaPath) || toAbsoluteBackendUrl(mediaPath);

    return {
      storageKey,
      mediaUrl: absoluteMediaUrl,
      previewUrl: absoluteMediaUrl,
    };
  } catch {
    return null;
  }
}

/**
 * Resolves a persisted storage key to a signed admin preview URL (for edit screens).
 */
export async function fetchAdminPreviewUrl(storageKey: string): Promise<string> {
  const trimmed = storageKey.trim();
  if (!trimmed || !isStorageKey(trimmed)) {
    return resolveMediaUrl(trimmed);
  }

  const res = await authFetch(
    `${API_URL}/api/admin/media/preview-url?key=${encodeURIComponent(trimmed)}`
  );
  if (!res.ok) {
    return '';
  }

  const data = await res.json();
  const mediaPath = data?.data?.mediaUrl as string | undefined;
  return mediaPath ? resolveMediaUrl(mediaPath) || toAbsoluteBackendUrl(mediaPath) : '';
}

export async function processImageFile(
  file: File,
  context: 'product' | 'banner' | 'banners' | 'category' | 'instagram' | 'general' | 'videos' = 'general',
  onError?: (msg: string) => void
): Promise<MediaUploadResult | null> {
  const isVideo = file.type.startsWith('video/');
  const isImage = file.type.startsWith('image/');

  if (!isImage && !isVideo) {
    onError?.('Only image or video files are supported.');
    return null;
  }

  const MAX_MB = isVideo ? 15 : 5;
  if (file.size > MAX_MB * 1024 * 1024) {
    onError?.(`File must be under ${MAX_MB}MB.`);
    return null;
  }

  const result = await uploadImage(file, context);
  if (!result) {
    onError?.('Upload failed. Please try again.');
  }
  return result;
}
