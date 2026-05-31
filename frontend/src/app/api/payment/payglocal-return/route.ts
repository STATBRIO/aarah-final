import { NextResponse } from 'next/server';

const FORWARDED_KEYS = [
  'x-gl-token',
  'merchantTxnId',
  'merchant_txn_id',
  'gid',
  'x-gl-gid',
  'status',
  'reasonCode',
  'reason_code',
  'message',
  'error',
  'reference',
] as const;

function maskToken(raw: string | null): string {
  if (!raw) return 'missing';
  const value = raw.trim();
  if (!value) return 'blank';
  if (value.length <= 12) return `${value.slice(0, 3)}...${value.length}`;
  return `${value.slice(0, 6)}...${value.slice(-6)}(len=${value.length})`;
}

function buildReturnRedirect(requestUrl: string, values: Map<string, string>): URL {
  const redirectUrl = new URL('/payment/return', requestUrl);
  values.forEach((v, k) => redirectUrl.searchParams.set(k, v));
  return redirectUrl;
}

export async function POST(request: Request) {
  const formData = await request.formData();
  const values = new Map<string, string>();
  for (const key of FORWARDED_KEYS) {
    const raw = formData.get(key);
    if (typeof raw === 'string' && raw.trim()) {
      values.set(key, raw.trim());
    }
  }

  const redirectUrl = buildReturnRedirect(request.url, values);

  if (process.env.NODE_ENV !== 'production') {
    const token = typeof formData.get('x-gl-token') === 'string' ? String(formData.get('x-gl-token')) : null;
    const merchantTxnId = values.get('merchantTxnId') ?? values.get('merchant_txn_id') ?? null;
    console.info('[PayGlocal return POST] received', {
      formDataKeys: Array.from(formData.keys()),
      tokenPresent: Boolean(token && token.trim()),
      tokenMasked: maskToken(token),
      merchantTxnId,
      redirectTarget: `${redirectUrl.pathname}${redirectUrl.search}`,
      forwardedKeys: Array.from(values.keys()),
    });
  }

  return NextResponse.redirect(redirectUrl, { status: 303 });
}

export async function GET(request: Request) {
  const source = new URL(request.url);
  const values = new Map<string, string>();
  source.searchParams.forEach((value, key) => {
    if (value && value.trim()) {
      values.set(key, value.trim());
    }
  });
  const redirectUrl = buildReturnRedirect(request.url, values);
  return NextResponse.redirect(redirectUrl, { status: 303 });
}
