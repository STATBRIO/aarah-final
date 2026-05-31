'use client';

import { useCart } from '@/context/CartContext';
import StorefrontImage from '@/components/ui/StorefrontImage';
import { useState, useEffect, useRef, Suspense } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import { ChevronRight, ShieldCheck, CreditCard, Smartphone, Building2, Lock, Loader2 } from 'lucide-react';
import Link from 'next/link';
import { API_URL, buildApiUrl } from '@/lib/api';
import { getClientAuthHeaders, unwrapApiResponse } from '@/lib/integrationAdapters';
import { getFriendlyErrorMessage } from '@/lib/errorUtils';
import type { Address, CartItem } from '@/types';
import {
  computeOrderSummary,
  resolveStoredCheckoutSummary,
  safeOrderAmount,
} from '@/lib/orderPricing';

function PaymentContent() {
  const router       = useRouter();
  const searchParams = useSearchParams();
  const mode         = searchParams.get('mode');
  const { cartItems, cartTotal, addresses, openCart } = useCart();

  const [mounted, setMounted]           = useState(false);
  const [isValidating, setIsValidating] = useState(true);
  const [paymentItems, setPaymentItems] = useState<CartItem[]>([]);
  const [paymentTotal, setPaymentTotal] = useState(0);
  const [isProcessing, setIsProcessing] = useState(false);
  const [orderError, setOrderError]     = useState<string | null>(null);
  const [useCheckoutSessions, setUseCheckoutSessions] = useState(false);
  const payInFlightRef = useRef(false);
  const [deliveryAddress, setDeliveryAddress] = useState<Address | null>(null);

  /** Code label only; amounts match checkout / validate API. */
  const [appliedCoupon, setAppliedCoupon] = useState<{ code: string } | null>(null);
  const [discountAmount, setDiscountAmount] = useState(0);
  const [freeShippingFromCoupon, setFreeShippingFromCoupon] = useState(false);
  const [finalTotal, setFinalTotal] = useState(0);

  useEffect(() => {
    const storedAddressId = sessionStorage.getItem('aarah_checkout_address_id');
    if (!storedAddressId) {
      router.replace('/checkout');
      return;
    }

    const foundAddress = addresses.find(
      (addr: Address) => Number(addr.id) === Number(storedAddressId),
    );
    if (!foundAddress) {
      sessionStorage.removeItem('aarah_checkout_address_id');
      router.replace('/checkout');
      return;
    }

    setDeliveryAddress(foundAddress);
    setIsValidating(false);
  }, [addresses, router]);

  useEffect(() => {
    fetch(buildApiUrl('/api/checkout/config'))
      .then((res) => (res.ok ? res.json() : null))
      .then((payload) => {
        const data = unwrapApiResponse<{ useCheckoutSessions?: boolean }>(payload);
        setUseCheckoutSessions(Boolean(data?.useCheckoutSessions));
      })
      .catch(() => setUseCheckoutSessions(false));
  }, []);

  useEffect(() => {
    if (isValidating) return;
    setMounted(true);

    let resolvedItems: CartItem[] = cartItems;
    let resolvedSubtotal = cartTotal;

    if (mode === 'buynow') {
      const buyNow = sessionStorage.getItem('aarah_buy_now');
      if (buyNow) {
        try {
          resolvedItems = JSON.parse(buyNow);
          resolvedSubtotal = resolvedItems.reduce((s, i) => s + i.price * i.quantity, 0);
        } catch {
          resolvedItems = cartItems;
          resolvedSubtotal = cartTotal;
        }
      }
    }

    setPaymentItems(resolvedItems);
    setPaymentTotal(resolvedSubtotal);

    const checkoutSummaryStr = sessionStorage.getItem('aarah_checkout_summary');
    if (checkoutSummaryStr) {
      try {
        const summary = JSON.parse(checkoutSummaryStr);
        if (summary.appliedCoupon?.code) {
          setAppliedCoupon({ code: String(summary.appliedCoupon.code) });
        } else {
          setAppliedCoupon(null);
        }
        const resolved = resolveStoredCheckoutSummary(summary, resolvedSubtotal);
        setDiscountAmount(resolved.discountAmount);
        setFinalTotal(resolved.finalTotal);
        setFreeShippingFromCoupon(Boolean(summary.freeShipping));
      } catch (e) {
        console.error('Failed to parse checkout summary', e);
        const fallback = computeOrderSummary(resolvedItems);
        setAppliedCoupon(null);
        setDiscountAmount(fallback.discountAmount);
        setFinalTotal(fallback.finalTotal);
        setFreeShippingFromCoupon(false);
      }
    } else {
      const savedResultStr = sessionStorage.getItem('aarah_coupon_validate_result');
      const savedCoupon = sessionStorage.getItem('aarah_applied_coupon');
      if (savedResultStr && savedCoupon) {
        try {
          const parsed = JSON.parse(savedCoupon) as { code?: string };
          const result = JSON.parse(savedResultStr) as {
            discountAmount?: unknown;
            freeShipping?: unknown;
            finalSubtotal?: unknown;
          };
          if (parsed?.code && result) {
            setAppliedCoupon({ code: parsed.code });
            const pricing = computeOrderSummary(resolvedItems, {
              discountAmount: safeOrderAmount(result.discountAmount),
              finalSubtotal: safeOrderAmount(result.finalSubtotal),
              freeShipping: Boolean(result.freeShipping),
            });
            setDiscountAmount(pricing.discountAmount);
            setFreeShippingFromCoupon(Boolean(result.freeShipping));
            setFinalTotal(pricing.finalTotal);
          }
        } catch {
          sessionStorage.removeItem('aarah_applied_coupon');
          sessionStorage.removeItem('aarah_coupon_validate_result');
          const fallback = computeOrderSummary(resolvedItems);
          setAppliedCoupon(null);
          setDiscountAmount(fallback.discountAmount);
          setFreeShippingFromCoupon(false);
          setFinalTotal(fallback.finalTotal);
        }
      } else {
        const fallback = computeOrderSummary(resolvedItems);
        setAppliedCoupon(null);
        setDiscountAmount(fallback.discountAmount);
        setFreeShippingFromCoupon(false);
        setFinalTotal(fallback.finalTotal);
      }
    }
  }, [mode, cartItems, cartTotal, isValidating]);

  const handlePayNow = async () => {
    if (payInFlightRef.current) {
      return;
    }
    if (!deliveryAddress) {
      setOrderError('Delivery address not found. Please go back and select an address.');
      return;
    }

    const resolvedAddressId = Number(deliveryAddress.id);
    if (!Number.isFinite(resolvedAddressId) || resolvedAddressId <= 0) {
      setOrderError('Invalid delivery address. Please go back to checkout and select your address again.');
      return;
    }

    payInFlightRef.current = true;
    setIsProcessing(true);
    setOrderError(null);

    try {
      const discountCode =
        appliedCoupon?.code ||
        sessionStorage.getItem('aarah_checkout_coupon_code') ||
        undefined;

      let idempotencyKey = sessionStorage.getItem('aarah_checkout_idempotency_key');
      if (!idempotencyKey) {
        idempotencyKey =
          typeof crypto !== 'undefined' && crypto.randomUUID
            ? crypto.randomUUID()
            : `idem-${Date.now()}`;
        sessionStorage.setItem('aarah_checkout_idempotency_key', idempotencyKey);
      }

      const checkoutBody: {
        addressId: number;
        discountCode?: string;
        idempotencyKey?: string;
      } = {
        addressId: resolvedAddressId,
        idempotencyKey,
      };
      if (discountCode) {
        checkoutBody.discountCode = discountCode;
      }

      let paymentReference: string;

      if (useCheckoutSessions) {
        const sessionRes = await fetch(`${API_URL}/api/checkout/sessions`, {
          method: 'POST',
          headers: getClientAuthHeaders({ 'Content-Type': 'application/json' }),
          body: JSON.stringify(checkoutBody),
        });
        if (!sessionRes.ok) {
          const errBody = await sessionRes.json().catch(() => ({}));
          const errData = unwrapApiResponse<{ message?: string }>(errBody);
          throw new Error(
            (typeof errBody?.message === 'string' && errBody.message) ||
              (typeof errData?.message === 'string' && errData.message) ||
              'Failed to start checkout',
          );
        }
        const sessionPayload = await sessionRes.json();
        const sessionData = unwrapApiResponse<{ sessionId?: string }>(sessionPayload);
        const sessionId =
          (typeof sessionData?.sessionId === 'string' && sessionData.sessionId) || '';
        if (!sessionId) {
          throw new Error('Checkout session was not created');
        }
        paymentReference = sessionId;
        sessionStorage.setItem('aarah_pending_checkout_session', sessionId);
      } else {
        const orderRes = await fetch(`${API_URL}/api/orders`, {
          method: 'POST',
          headers: getClientAuthHeaders({ 'Content-Type': 'application/json' }),
          body: JSON.stringify(checkoutBody),
        });

        if (!orderRes.ok) {
          const errBody = await orderRes.json().catch(() => ({}));
          const errData = unwrapApiResponse<{ message?: string }>(errBody);
          const errMsg =
            (typeof errBody?.message === 'string' && errBody.message) ||
            (typeof errData?.message === 'string' && errData.message) ||
            'Failed to create order';
          throw new Error(errMsg);
        }

        const orderPayload = await orderRes.json();
        const orderData = unwrapApiResponse<{ orderNumber?: string; reused?: boolean }>(orderPayload);
        const orderNumber =
          (typeof orderData?.orderNumber === 'string' && orderData.orderNumber) ||
          (typeof orderPayload?.orderNumber === 'string' ? orderPayload.orderNumber : '');

        if (!orderNumber) {
          throw new Error('Order was created but no order number was returned');
        }

        paymentReference = orderNumber;
        sessionStorage.setItem('aarah_pending_order_number', orderNumber);
      }

      const payBody = useCheckoutSessions
        ? { checkoutSessionId: paymentReference }
        : { orderNumber: paymentReference };

      const payRes = await fetch(`${API_URL}/api/payment/create-order`, {
        method: 'POST',
        headers: getClientAuthHeaders({ 'Content-Type': 'application/json' }),
        body: JSON.stringify(payBody),
      });

      if (!payRes.ok) {
        const errBody = await payRes.json().catch(() => ({}));
        const errData = unwrapApiResponse<{ message?: string }>(errBody);
        const errMsg =
          (typeof errBody?.message === 'string' && errBody.message) ||
          (typeof errData?.message === 'string' && errData.message) ||
          'Failed to initiate payment';
        throw new Error(errMsg);
      }

      const payPayload = await payRes.json();
      const payData = unwrapApiResponse<{ paymentUrl?: string }>(payPayload);
      const paymentUrl =
        (typeof payData?.paymentUrl === 'string' && payData.paymentUrl) ||
        (typeof payPayload?.paymentUrl === 'string' ? payPayload.paymentUrl : '');

      if (!paymentUrl) {
        throw new Error('Payment gateway did not return a checkout URL');
      }

      const normalizedPaymentUrl = paymentUrl.trim();
      const lowerPaymentUrl = normalizedPaymentUrl.toLowerCase();
      if (
        lowerPaymentUrl.includes('/payment/return') &&
        !lowerPaymentUrl.includes('payglocal')
      ) {
        throw new Error(
          'Payment gateway returned an invalid checkout URL. Please try again or contact support.',
        );
      }

      window.location.assign(normalizedPaymentUrl);
    } catch (err: unknown) {
      setOrderError(getFriendlyErrorMessage(err, 'Payment could not be started. Please try again.'));
    } finally {
      setIsProcessing(false);
      payInFlightRef.current = false;
    }
  };

  if (!mounted || isValidating) return (
    <div className="min-h-screen bg-[#FAFAFA] flex items-center justify-center pt-20">
      <Loader2 className="w-8 h-8 animate-spin text-gray-400" />
    </div>
  );

  if (paymentItems.length === 0) {
    return (
      <main className="min-h-screen bg-[#FAFAFA] flex flex-col items-center justify-center px-4 pt-48 pb-20">
        <h1 className="font-serif text-3xl text-primary-dark mb-4 tracking-widest uppercase">Your Bag is Empty</h1>
        <Link href="/shop" className="bg-primary-dark text-white px-10 py-4 font-sans text-xs font-bold tracking-[0.2em] uppercase mt-4 hover:bg-black transition-colors">RETURN TO SHOP</Link>
      </main>
    );
  }

  return (
    <main className="min-h-screen bg-[#FAFAFA] pt-48 pb-20">
      <div className="max-w-content mx-auto px-4 sm:px-6 lg:px-8">
        <nav className="flex items-center text-[11px] font-sans tracking-[0.1em] text-gray-500 mb-10">
          <button onClick={openCart} className="hover:text-primary-dark transition-colors cursor-pointer uppercase">Cart</button>
          <ChevronRight className="w-3 h-3 mx-2" />
          <Link href="/checkout" className="hover:text-primary-dark transition-colors uppercase">Shipping</Link>
          <ChevronRight className="w-3 h-3 mx-2" />
          <span className="text-primary-dark uppercase font-bold">Payment</span>
        </nav>

        <h1 className="font-serif text-3xl md:text-4xl text-primary-dark mb-10">Secure Checkout</h1>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-12 lg:gap-20 items-start">
          <div className="lg:col-span-7 flex flex-col space-y-8">

            {/* Address summary */}
            {deliveryAddress ? (
              <div className="bg-white p-6 border border-gray-200 flex flex-col sm:flex-row justify-between sm:items-center shadow-sm">
                <div>
                  <span className="font-sans text-[10px] text-gray-400 tracking-widest uppercase block mb-2">Delivering To</span>
                  <p className="font-sans text-xs text-primary-dark font-bold uppercase tracking-wider">{deliveryAddress.name} — {deliveryAddress.postalCode}</p>
                  <p className="font-sans text-[11px] text-gray-500 mt-2 uppercase truncate max-w-md">{deliveryAddress.address}, {deliveryAddress.city}</p>
                </div>
                <Link href="/checkout" className="font-sans text-[10px] text-gray-400 tracking-widest uppercase underline underline-offset-4 hover:text-primary-dark mt-4 sm:mt-0 transition-colors">Change</Link>
              </div>
            ) : (
              <div className="bg-amber-50 border border-amber-200 p-4">
                <p className="font-sans text-[11px] text-amber-700 tracking-widest uppercase">
                  ⚠ No delivery address. <Link href="/checkout" className="underline">Go back to add one.</Link>
                </p>
              </div>
            )}

            {/* Payment method info */}
            <div className="bg-white border border-gray-200 shadow-sm">
              <div className="p-6 border-b border-gray-100 bg-[#F9F9F9] flex items-center space-x-2">
                <ShieldCheck className="w-5 h-5 text-green-600" strokeWidth={1.5} />
                <h2 className="font-sans text-[13px] font-bold text-primary-dark tracking-widest uppercase">Secure Payment</h2>
              </div>
              <div className="p-6">
                <p className="font-sans text-[11px] text-gray-500 uppercase tracking-widest mb-6">
                  You will be redirected to PayGlocal secure checkout to complete your payment.
                </p>
                <div className="flex items-center space-x-4">
                  <div className="flex items-center space-x-2 px-4 py-2 bg-gray-50 border border-gray-100 rounded">
                    <CreditCard className="w-4 h-4 text-gray-400" strokeWidth={1.5} />
                    <span className="font-sans text-[10px] text-gray-500 uppercase tracking-widest">Cards</span>
                  </div>
                  <div className="flex items-center space-x-2 px-4 py-2 bg-gray-50 border border-gray-100 rounded">
                    <Smartphone className="w-4 h-4 text-gray-400" strokeWidth={1.5} />
                    <span className="font-sans text-[10px] text-gray-500 uppercase tracking-widest">UPI</span>
                  </div>
                  <div className="flex items-center space-x-2 px-4 py-2 bg-gray-50 border border-gray-100 rounded">
                    <Building2 className="w-4 h-4 text-gray-400" strokeWidth={1.5} />
                    <span className="font-sans text-[10px] text-gray-500 uppercase tracking-widest">Net Banking</span>
                  </div>
                </div>
              </div>
            </div>

            <div className="flex items-start space-x-3 text-gray-400 bg-[#F9F9F9] p-6 border border-gray-100">
              <Lock className="w-4 h-4 flex-shrink-0 mt-0.5" strokeWidth={1.5} />
              <p className="font-sans text-[10px] tracking-wider leading-relaxed uppercase">
                256-bit SSL encryption. Payments processed by PayGlocal.
              </p>
            </div>

            {orderError && (
              <div className="bg-red-50 border border-red-200 p-4">
                <p className="font-sans text-[11px] text-semantic-error tracking-widest uppercase">{orderError}</p>
              </div>
            )}

          </div>

          {/* Order summary */}
          <div className="lg:col-span-5 bg-[#F4F4F4] p-8 lg:p-10 border border-gray-100 shadow-sm sticky top-32">
            <h3 className="font-sans text-[11px] font-bold tracking-widest uppercase text-primary-dark mb-8">ORDER SUMMARY</h3>

            <div className="flex flex-col space-y-6 mb-8 max-h-[30vh] overflow-y-auto pr-2">
              {paymentItems.map(item => (
                <div key={`${item.id}-${item.size}`} className="flex space-x-4">
                  <div className="relative w-16 h-20 bg-gray-200 flex-shrink-0 border border-gray-200">
                    <StorefrontImage src={item.image} alt={item.name} fill className="object-cover" sizes="64px" />
                    <div className="absolute -top-2 -right-2 bg-primary-dark text-white text-[9px] font-bold w-4 h-4 rounded-full flex items-center justify-center">{item.quantity}</div>
                  </div>
                  <div className="flex flex-col flex-1 justify-center">
                    <div className="flex justify-between items-start mb-2">
                      <h4 className="font-sans text-[10px] font-bold text-primary-dark pr-4 uppercase tracking-widest line-clamp-1">{item.name}</h4>
                      <span className="font-sans text-[11px] font-bold text-primary-dark">₹{(item.price * item.quantity).toLocaleString('en-IN')}</span>
                    </div>
                    <p className="font-sans text-[10px] text-gray-500 uppercase tracking-wider">SIZE: {item.size}</p>
                  </div>
                </div>
              ))}
            </div>

            <div className="border-t border-gray-200 pt-6 space-y-4">
              <div className="flex justify-between text-[11px] font-sans tracking-widest uppercase">
                <span className="text-gray-500">Subtotal</span>
                <span className="font-bold text-primary-dark">₹{paymentTotal.toLocaleString('en-IN')}</span>
              </div>
              {appliedCoupon && (discountAmount > 0 || freeShippingFromCoupon) && (
                <div className="flex justify-between text-[11px] font-sans tracking-widest uppercase">
                  <span className="text-gray-500">
                    Discount ({appliedCoupon.code})
                    {freeShippingFromCoupon ? ' (FREE SHIPPING)' : ''}
                  </span>
                  <span className="font-bold text-semantic-success">
                    {discountAmount > 0 ? `-₹${discountAmount.toLocaleString('en-IN')}` : 'APPLIED'}
                  </span>
                </div>
              )}

            </div>

            <div className="border-t border-gray-200 mt-6 pt-6 flex justify-between items-end mb-8">
              <div className="flex flex-col">
                <span className="font-sans text-[11px] font-bold tracking-widest uppercase text-primary-dark mb-2">TOTAL</span>
                <span className="font-sans text-[9px] tracking-widest text-gray-400 uppercase">VAT INCLUDED</span>
              </div>
              <div className="flex flex-col items-end">
                <span className="font-sans text-[9px] text-gray-400 mb-2">INR</span>
                <span className="font-sans text-2xl font-bold text-primary-dark">₹{finalTotal.toLocaleString('en-IN')}</span>
              </div>
            </div>

            <button
              onClick={handlePayNow}
              disabled={isProcessing || !deliveryAddress || paymentItems.length === 0}
              className={`w-full flex items-center justify-center py-4 font-sans text-[12px] font-bold tracking-[0.2em] uppercase transition-all shadow-md ${isProcessing || !deliveryAddress ? 'bg-gray-300 text-gray-500 cursor-not-allowed' : 'bg-[#191919] text-white hover:bg-black'}`}
            >
              {isProcessing ? (
                <div className="flex items-center space-x-2">
                  <div className="w-4 h-4 border-2 border-gray-500 border-t-transparent rounded-full animate-spin" />
                  <span>Processing...</span>
                </div>
              ) : `PAY ₹${finalTotal.toLocaleString('en-IN')}`}
            </button>

            <p className="font-sans text-[9px] text-gray-400 text-center mt-4 tracking-widest uppercase">
              You&apos;ll be redirected to PayGlocal to complete payment
            </p>
          </div>
        </div>
      </div>
    </main>
  );
}

export default function PaymentPage() {
  return (
    <Suspense fallback={<div className="min-h-screen flex items-center justify-center bg-[#FAFAFA] pt-48"><Loader2 className="w-8 h-8 text-gray-300 animate-spin" /></div>}>
      <PaymentContent />
    </Suspense>
  );
}
