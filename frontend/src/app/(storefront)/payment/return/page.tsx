'use client';

import { Suspense, useCallback, useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { Loader2, CheckCircle2, XCircle } from 'lucide-react';
import { buildApiUrl } from '@/lib/api';
import { authFetch, unwrapApiResponse } from '@/lib/integrationAdapters';

type PollState =
  | 'polling'
  | 'reconciling'
  | 'success'
  | 'failed'
  | 'delayed'
  | 'timeout'
  | 'auth_error'
  | 'network_error';

type StatusVariant = 'failed' | 'auth_error' | 'network_error';

type PaymentStatusResponse = {
  paymentStatus?: string;
  orderNumber?: string;
};

type ReturnForensicsResponse = {
  hostedSessionLikelyInvalidated?: boolean;
  statusVerifyOutcome?: string;
  statusVerifyGatewayStatus?: string;
  initiateReasonCode?: string;
  diagnosticCode?: string;
  message?: string;
};

const SUCCESS_STATUSES = new Set([
  'SUCCESS',
  'PAID',
  'CAPTURED',
  'CONFIRMED',
  'AUTHORIZED',
  'SENT_FOR_CAPTURE',
  'PENDING_SETTLEMENT',
]);
const FAILURE_STATUSES = new Set(['FAILED', 'CANCELLED', 'DECLINED']);

const POLL_INTERVAL_MS = 3000;
const MAX_POLL_ATTEMPTS = 30;
const AUTO_RECONCILE_AFTER_ATTEMPTS = 5;
const DELAYED_UI_AFTER_ATTEMPTS = 10;

function clearPendingSession() {
  sessionStorage.removeItem('aarah_pending_order_number');
  sessionStorage.removeItem('aarah_pending_checkout_session');
  sessionStorage.removeItem('aarah_checkout_idempotency_key');
  sessionStorage.removeItem('aarah_checkout_summary');
  sessionStorage.removeItem('aarah_checkout_coupon_code');
  sessionStorage.removeItem('aarah_applied_coupon');
  sessionStorage.removeItem('aarah_coupon_validate_result');
  sessionStorage.removeItem('aarah_coupon_validate_meta');
}

function maskToken(raw: string | null): string {
  if (!raw) return 'missing';
  const v = raw.trim();
  if (!v) return 'blank';
  if (v.length <= 12) return `${v.slice(0, 3)}...${v.length}`;
  return `${v.slice(0, 6)}...${v.slice(-6)}(len=${v.length})`;
}

function PaymentReturnContent() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const [reference, setReference] = useState<string | null>(null);
  const [orderNumber, setOrderNumber] = useState<string | null>(null);
  const [pollState, setPollState] = useState<PollState>('polling');
  const [pollAttempt, setPollAttempt] = useState(0);
  const [setupDiagnostic, setSetupDiagnostic] = useState<string | null>(null);
  const pollStateRef = useRef(pollState);
  pollStateRef.current = pollState;
  const autoReconcileDoneRef = useRef(false);
  const reconcileInFlightRef = useRef(false);
  const forensicsDoneRef = useRef(false);

  const applyTerminalStatus = useCallback((status: string) => {
    if (SUCCESS_STATUSES.has(status)) {
      clearPendingSession();
      setPollState('success');
      return true;
    }
    if (FAILURE_STATUSES.has(status)) {
      setPollState('failed');
      return true;
    }
    return false;
  }, []);

  const fetchStatus = useCallback(async (ref: string) => {
    const statusUrl = buildApiUrl(`/api/payment/status?reference=${encodeURIComponent(ref)}`);
    const res = await authFetch(statusUrl);
    if (!res.ok) {
      return { ok: false as const, status: res.status };
    }
    const payload = await res.json();
    const data = unwrapApiResponse<PaymentStatusResponse>(payload);
    const status = (data?.paymentStatus || '').toUpperCase();
    if (data?.orderNumber) setOrderNumber(data.orderNumber);
    return { ok: true as const, status };
  }, []);

  const runReconcile = useCallback(
    async (ref: string, manual: boolean) => {
      if (reconcileInFlightRef.current) return;
      if (!manual && autoReconcileDoneRef.current) return;

      reconcileInFlightRef.current = true;
      if (!manual) {
        autoReconcileDoneRef.current = true;
      }
      setPollState('reconciling');

      try {
        const url = buildApiUrl(`/api/payment/reconcile?reference=${encodeURIComponent(ref)}`);
        const res = await authFetch(url, { method: 'POST' });
        if (!res.ok) {
          if (!manual) setPollState('delayed');
          return;
        }
        const payload = await res.json();
        const data = unwrapApiResponse<PaymentStatusResponse>(payload);
        const status = (data?.paymentStatus || '').toUpperCase();
        if (data?.orderNumber) setOrderNumber(data.orderNumber);
        if (applyTerminalStatus(status)) {
          return;
        }
        if (!manual) {
          setPollState('delayed');
        }
      } catch {
        if (!manual) setPollState('network_error');
      } finally {
        reconcileInFlightRef.current = false;
      }
    },
    [applyTerminalStatus],
  );

  useEffect(() => {
    const payglocalMerchantTxnId =
      searchParams.get('merchantTxnId') || searchParams.get('merchant_txn_id');
    const queryRef = searchParams.get('reference');
    const orderRef = sessionStorage.getItem('aarah_pending_order_number');
    const sessionRef = sessionStorage.getItem('aarah_pending_checkout_session');
    const ref = payglocalMerchantTxnId || queryRef || sessionRef || orderRef;
    setReference(ref);
    if (typeof window !== 'undefined' && ref) {
      console.info('[PayGlocal return] payment reference for status/reconcile:', ref, {
        fromPayGlocalQuery: payglocalMerchantTxnId,
        fromSessionOrder: orderRef,
        fromSessionCheckout: sessionRef,
        returnQueryKeys: Array.from(searchParams.keys()),
      });
    }
    if (!ref) {
      setPollState('timeout');
      return;
    }

    if (!forensicsDoneRef.current) {
      forensicsDoneRef.current = true;
      const queryParams: Record<string, string> = {};
      searchParams.forEach((value, key) => {
        queryParams[key] = value;
      });
      const token = searchParams.get('x-gl-token');
      if (process.env.NODE_ENV !== 'production') {
        console.info('[PayGlocal return] token in searchParams', {
          tokenPresent: Boolean(token && token.trim()),
          tokenMasked: maskToken(token),
          queryParamKeys: Object.keys(queryParams),
        });
      }
      const forensicsBody = {
        reference: ref,
        gid: searchParams.get('gid') || searchParams.get('x-gl-gid') || undefined,
        merchantTxnId:
          searchParams.get('merchantTxnId') ||
          searchParams.get('merchant_txn_id') ||
          undefined,
        status: searchParams.get('status') || undefined,
        reasonCode: searchParams.get('reasonCode') || searchParams.get('reason_code') || undefined,
        message: searchParams.get('message') || searchParams.get('error') || undefined,
        queryParams,
      };
      if (process.env.NODE_ENV !== 'production') {
        console.info('[PayGlocal return] return-forensics payload token forwarding', {
          tokenForwarded: typeof forensicsBody.queryParams?.['x-gl-token'] === 'string',
          tokenMasked: maskToken(forensicsBody.queryParams?.['x-gl-token'] || null),
          queryParamCount: Object.keys(forensicsBody.queryParams || {}).length,
        });
      }
      void authFetch(buildApiUrl('/api/payment/return-forensics'), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(forensicsBody),
      })
        .then(async (res) => {
          if (!res.ok) return;
          const payload = await res.json();
          const data = unwrapApiResponse<ReturnForensicsResponse>(payload);
          if (data?.diagnosticCode) {
            setSetupDiagnostic(data.diagnosticCode);
          } else if (data?.hostedSessionLikelyInvalidated) {
            setSetupDiagnostic('HOSTED_SESSION_INVALIDATED');
          }
          if (data?.hostedSessionLikelyInvalidated) {
            console.warn('[PayGlocal] Hosted checkout session likely invalidated', data);
          }
        })
        .catch(() => {
          /* diagnostics must not block return-page polling */
        });
    }

    let attempts = 0;
    let networkFailures = 0;
    const maxNetworkFailures = 3;
    let cancelled = false;
    let timer: ReturnType<typeof setInterval> | null = null;

    const activeStates = new Set<PollState>(['polling', 'delayed', 'reconciling']);

    const stopPolling = () => {
      cancelled = true;
      if (timer) {
        clearInterval(timer);
        timer = null;
      }
    };

    const poll = async () => {
      if (cancelled || !activeStates.has(pollStateRef.current)) {
        return;
      }
      attempts += 1;
      setPollAttempt(attempts);

      try {
        const result = await fetchStatus(ref);

        if (!result.ok) {
          if (result.status === 401 || result.status === 403) {
            stopPolling();
            setPollState('auth_error');
            return;
          }
          if (attempts >= MAX_POLL_ATTEMPTS) {
            stopPolling();
            setPollState('timeout');
          }
          return;
        }

        networkFailures = 0;
        if (applyTerminalStatus(result.status)) {
          stopPolling();
          return;
        }

        if (
          attempts >= AUTO_RECONCILE_AFTER_ATTEMPTS &&
          !autoReconcileDoneRef.current &&
          !reconcileInFlightRef.current
        ) {
          void runReconcile(ref, false);
        }

        if (attempts >= DELAYED_UI_AFTER_ATTEMPTS && pollStateRef.current === 'polling') {
          setPollState('delayed');
        }

        if (attempts >= MAX_POLL_ATTEMPTS) {
          stopPolling();
          if (pollStateRef.current !== 'delayed' && pollStateRef.current !== 'reconciling') {
            setPollState('timeout');
          }
        }
      } catch {
        networkFailures += 1;
        if (networkFailures >= maxNetworkFailures) {
          stopPolling();
          setPollState('network_error');
          return;
        }
        if (attempts >= MAX_POLL_ATTEMPTS) {
          stopPolling();
          setPollState('timeout');
        }
      }
    };

    poll();
    timer = setInterval(poll, POLL_INTERVAL_MS);
    return () => {
      stopPolling();
    };
  }, [searchParams, fetchStatus, applyTerminalStatus, runReconcile]);

  const displayRef = orderNumber || reference;

  const handleManualReconcile = useCallback(() => {
    if (reference) {
      void runReconcile(reference, true);
    }
  }, [reference, runReconcile]);

  if (pollState === 'polling') {
    return (
      <main className="min-h-screen bg-[#FAFAFA] pt-48 pb-20 flex flex-col items-center px-4">
        <PaymentPollingCard displayRef={displayRef} attempt={pollAttempt} />
      </main>
    );
  }

  if (pollState === 'reconciling') {
    return (
      <main className="min-h-screen bg-[#FAFAFA] pt-48 pb-20 flex flex-col items-center px-4">
        <PaymentReconcilingCard displayRef={displayRef} />
      </main>
    );
  }

  if (pollState === 'success') {
    return (
      <main className="min-h-screen bg-[#FAFAFA] pt-48 pb-20 flex flex-col items-center px-4">
        <PaymentSuccessCard
          displayRef={displayRef}
          onViewOrders={() => router.push('/account?tab=orders')}
        />
      </main>
    );
  }

  if (pollState === 'delayed' || pollState === 'timeout') {
    return (
      <main className="min-h-screen bg-[#FAFAFA] pt-48 pb-20 flex flex-col items-center px-4">
        <PaymentDelayedCard
          displayRef={displayRef}
          variant={pollState}
          setupDiagnostic={setupDiagnostic}
          onReconcile={handleManualReconcile}
        />
      </main>
    );
  }

  return (
    <main className="min-h-screen bg-[#FAFAFA] pt-48 pb-20 flex flex-col items-center px-4">
      <PaymentStatusCard variant={pollState as StatusVariant} displayRef={displayRef} />
    </main>
  );
}

function PaymentPollingCard({
  displayRef,
  attempt,
}: {
  displayRef: string | null;
  attempt: number;
}) {
  return (
    <Card className="max-w-md w-full bg-white border border-gray-200 shadow-sm p-10 text-center">
      <Loader2 className="w-10 h-10 animate-spin text-gray-400 mx-auto mb-6" />
      <h1 className="font-serif text-2xl text-primary-dark tracking-widest uppercase mb-4">
        Confirming payment
      </h1>
      <p className="font-sans text-[11px] text-gray-600 tracking-widest uppercase leading-relaxed">
        We&apos;re checking your payment status. This usually takes a few seconds.
        {displayRef ? ` Reference: ${displayRef}.` : ''}
      </p>
      {attempt > 0 && (
        <p className="font-sans text-[10px] text-gray-400 tracking-widest uppercase mt-4">
          Step {attempt} — awaiting confirmation
        </p>
      )}
    </Card>
  );
}

function PaymentReconcilingCard({ displayRef }: { displayRef: string | null }) {
  return (
    <Card className="max-w-md w-full bg-white border border-gray-200 shadow-sm p-10 text-center">
      <Loader2 className="w-10 h-10 animate-spin text-gray-400 mx-auto mb-6" />
      <h1 className="font-serif text-2xl text-primary-dark tracking-widest uppercase mb-4">
        Verifying with gateway
      </h1>
      <p className="font-sans text-[11px] text-gray-600 tracking-widest uppercase leading-relaxed">
        Your payment may be complete. We&apos;re confirming securely with PayGlocal — please stay on
        this page.
        {displayRef ? ` Reference: ${displayRef}.` : ''}
      </p>
    </Card>
  );
}

function PaymentSuccessCard({
  displayRef,
  onViewOrders,
}: {
  displayRef: string | null;
  onViewOrders: () => void;
}) {
  return (
    <Card className="max-w-md w-full bg-white border border-gray-200 shadow-sm p-10 text-center">
      <CheckCircle2 className="w-12 h-12 text-green-600 mx-auto mb-6" />
      <h1 className="font-serif text-2xl text-primary-dark tracking-widest uppercase mb-4">
        Payment successful
      </h1>
      <p className="font-sans text-[11px] text-gray-600 tracking-widest uppercase leading-relaxed mb-8">
        Your order is confirmed.
        {displayRef ? ` Order ${displayRef}.` : ''}
      </p>
      <button
        type="button"
        onClick={onViewOrders}
        className="inline-block bg-[#191919] text-white px-8 py-4 text-[11px] font-bold uppercase tracking-widest hover:bg-black transition-colors mb-4 w-full"
      >
        View orders
      </button>
      <Link
        href="/shop"
        className="inline-block text-[11px] font-bold uppercase tracking-widest text-gray-600 hover:text-primary-dark"
      >
        Continue shopping
      </Link>
    </Card>
  );
}

function setupDiagnosticMessage(code: string | null): string | null {
  if (code === 'API_KEY_MISSING') {
    return 'Optional: set PAYGLOCAL_API_KEY on the backend (PayGlocal Key Management) to auto-confirm here, or check order status in your account later.';
  }
  if (code === 'HOSTED_SESSION_INVALIDATED') {
    return 'Hosted checkout may have failed on PayGlocal. Check the PayGlocal dashboard for this transaction.';
  }
  return null;
}

function PaymentDelayedCard({
  displayRef,
  variant,
  setupDiagnostic,
  onReconcile,
}: {
  displayRef: string | null;
  variant: 'delayed' | 'timeout';
  setupDiagnostic: string | null;
  onReconcile: () => void;
}) {
  const title = variant === 'timeout' ? 'Still confirming' : 'Taking a little longer';
  const diagnosticHint = setupDiagnosticMessage(setupDiagnostic);
  const message =
    diagnosticHint ??
    (variant === 'timeout'
      ? 'Confirmation is slower than usual. If you completed payment, we can check again with the gateway.'
      : 'We haven\'t received a callback yet — this is normal in local development. We\'re still verifying your payment.');

  return (
    <Card className="max-w-md w-full bg-white border border-gray-200 shadow-sm p-10 text-center">
      <Loader2 className="w-10 h-10 text-gray-400 mx-auto mb-6 animate-spin" />
      <h1 className="font-serif text-2xl text-primary-dark tracking-widest uppercase mb-4">{title}</h1>
      <p className="font-sans text-[11px] text-gray-600 tracking-widest uppercase leading-relaxed mb-8">
        {message}
        {displayRef ? ` Reference: ${displayRef}.` : ''}
      </p>
      <button
        type="button"
        onClick={onReconcile}
        className="inline-block bg-[#191919] text-white px-8 py-4 text-[11px] font-bold uppercase tracking-widest hover:bg-black transition-colors mb-4 w-full"
      >
        Check payment again
      </button>
      <Link
        href="/account?tab=orders"
        className="inline-block text-[11px] font-bold uppercase tracking-widest text-gray-600 hover:text-primary-dark"
      >
        View orders
      </Link>
    </Card>
  );
}

function PaymentStatusCard({
  variant,
  displayRef,
}: {
  variant: StatusVariant;
  displayRef: string | null;
}) {
  const isFailed = variant === 'failed';
  const isAuth = variant === 'auth_error';
  const isNetwork = variant === 'network_error';

  let title = 'Payment issue';
  let message = 'Something went wrong while confirming your payment.';
  let href = '/checkout';
  let cta = 'Try again';

  if (isFailed) {
    title = 'Payment not completed';
    message = 'Your payment was not completed. You can try again from checkout.';
  } else if (isAuth) {
    title = 'Unable to verify payment';
    message =
      'Your session may have expired. Please sign in again, then check your order history.';
    href = '/login';
    cta = 'Sign in';
  } else if (isNetwork) {
    title = 'Connection problem';
    message = 'We could not reach our server. If you completed payment, try again in a moment.';
    href = '/payment/return';
    cta = 'Retry';
  }

  return (
    <Card className="max-w-md w-full bg-white border border-gray-200 shadow-sm p-10 text-center">
      {isFailed || isAuth ? (
        <XCircle className="w-12 h-12 text-red-500 mx-auto mb-6" />
      ) : (
        <Loader2 className="w-10 h-10 text-gray-400 mx-auto mb-6" />
      )}
      <h1 className="font-serif text-2xl text-primary-dark tracking-widest uppercase mb-4">{title}</h1>
      <p className="font-sans text-[11px] text-gray-600 tracking-widest uppercase leading-relaxed mb-8">
        {message}
        {displayRef ? ` Reference: ${displayRef}.` : ''}
      </p>
      <Link
        href={href}
        className="inline-block bg-[#191919] text-white px-8 py-4 text-[11px] font-bold uppercase tracking-widest hover:bg-black transition-colors"
      >
        {cta}
      </Link>
    </Card>
  );
}

function Card({
  className,
  children,
}: {
  className?: string;
  children: React.ReactNode;
}) {
  return <div className={className}>{children}</div>;
}

function ReturnFallback() {
  return (
    <div className="min-h-screen flex items-center justify-center bg-[#FAFAFA] pt-48">
      <Loader2 className="w-8 h-8 text-gray-300 animate-spin" />
    </div>
  );
}

export default function PaymentReturnPage() {
  return (
    <Suspense fallback={<ReturnFallback />}>
      <PaymentReturnContent />
    </Suspense>
  );
}
