import type { Address } from '@/types';

/** Shape accepted from checkout modals, account form, etc. */
export type FrontendAddressInput = {
  id?: number;
  name?: string;
  address?: string;
  city?: string;
  state?: string;
  postalCode?: string;
  phone?: string;
  email?: string;
  firstName?: string;
  lastName?: string;
  addressLine1?: string;
  addressLine2?: string;
};

export type BackendAddressRequest = {
  firstName: string;
  lastName: string;
  phone: string;
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  postalCode: string;
  country: string;
  isDefault?: boolean;
};

export function mapFrontendToAddressRequest(input: FrontendAddressInput): BackendAddressRequest {
  let firstName = (input.firstName ?? '').trim();
  let lastName = (input.lastName ?? '').trim();

  if (!firstName && !lastName && input.name) {
    const parts = input.name.trim().split(/\s+/).filter(Boolean);
    firstName = parts[0] ?? '';
    lastName = parts.slice(1).join(' ');
  }

  if (!firstName) {
    firstName = 'Customer';
  }
  if (!lastName) {
    lastName = '-';
  }

  const phoneDigits = (input.phone ?? '').replace(/\D/g, '');
  const phone = phoneDigits.length >= 10 ? phoneDigits.slice(-10) : phoneDigits;

  return {
    firstName,
    lastName,
    phone,
    addressLine1: (input.addressLine1 ?? input.address ?? '').trim(),
    addressLine2: (input.addressLine2 ?? '').trim() || undefined,
    city: (input.city ?? '').trim(),
    state: (input.state ?? '').trim(),
    postalCode: (input.postalCode ?? '').trim(),
    country: 'India',
    isDefault: false,
  };
}

export function mapApiAddressToFrontend(api: Record<string, unknown>): Address {
  const id = Number(api.id);
  const firstName = String(api.firstName ?? '');
  const lastName = String(api.lastName ?? '');
  const combinedName = [firstName, lastName].filter(p => p && p !== '-').join(' ').trim();
  const legacyName = typeof api.name === 'string' ? api.name : '';

  return {
    id,
    name: combinedName || legacyName || firstName || 'Customer',
    address: String(api.addressLine1 ?? api.address ?? ''),
    city: String(api.city ?? ''),
    state: typeof api.state === 'string' ? api.state : undefined,
    postalCode: String(api.postalCode ?? ''),
    phone: String(api.phone ?? ''),
    email: typeof api.email === 'string' ? api.email : undefined,
  };
}

export function normalizeAddressList(payload: unknown): Address[] {
  if (!payload) return [];
  const list = Array.isArray(payload)
    ? payload
    : Array.isArray((payload as { addresses?: unknown }).addresses)
      ? (payload as { addresses: unknown[] }).addresses
      : Array.isArray((payload as { data?: unknown }).data)
        ? (payload as { data: unknown[] }).data
        : [];
  return list
    .map(item => mapApiAddressToFrontend(item as Record<string, unknown>))
    .filter(a => Number.isFinite(a.id) && a.id > 0);
}

export function isValidBackendAddressId(id: unknown): id is number {
  const n = Number(id);
  return Number.isFinite(n) && n > 0 && Number.isInteger(n);
}
