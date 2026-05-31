/**
 * Storefront order summary pricing.
 *
 * Shipping is complimentary — totals are merchandise only (after coupon discounts).
 * Backend `ShippingCostService` uses `aarah.shipping.standard-rate=0`; keep UI aligned here.
 */

export interface CouponPricingInput {
  finalSubtotal?: number;
  discountAmount?: number;
  freeShipping?: boolean;
}

export interface OrderSummaryNumbers {
  rawSubtotal: number;
  subtotalAfterDiscount: number;
  discountAmount: number;
  finalTotal: number;
}

export interface StoredCheckoutSummaryInput {
  subtotal?: unknown;
  discountAmount?: unknown;
  subtotalAfterDiscount?: unknown;
  finalTotal?: unknown;
  /** Legacy field from older checkout sessions — stripped when recalculating. */
  shippingFee?: unknown;
}

export function safeOrderAmount(v: unknown): number {
  if (v == null) return 0;
  if (typeof v === 'number') return Number.isFinite(v) ? v : 0;
  const n = Number(v);
  return Number.isFinite(n) ? n : 0;
}

/** Sum of line totals (price × quantity). */
export function computeLineSubtotal(items: { price: number; quantity: number }[]): number {
  return items.reduce(
    (sum, item) => sum + safeOrderAmount(item.price) * safeOrderAmount(item.quantity),
    0,
  );
}

/** Authoritative checkout/payment totals — no shipping component. */
export function computeOrderSummary(
  items: { price: number; quantity: number }[],
  coupon?: CouponPricingInput | null,
): OrderSummaryNumbers {
  const rawSubtotal = computeLineSubtotal(items);
  const hasCoupon = Boolean(coupon);
  const discountAmount = hasCoupon ? safeOrderAmount(coupon!.discountAmount) : 0;

  const subtotalAfterDiscount =
    hasCoupon && coupon!.finalSubtotal != null
      ? safeOrderAmount(coupon!.finalSubtotal)
      : Math.max(0, rawSubtotal - discountAmount);

  return {
    rawSubtotal,
    subtotalAfterDiscount,
    discountAmount,
    finalTotal: subtotalAfterDiscount,
  };
}

/**
 * Rehydrate totals from sessionStorage, correcting legacy summaries that included shippingFee.
 */
export function resolveStoredCheckoutSummary(
  stored: StoredCheckoutSummaryInput,
  fallbackLineSubtotal: number,
): OrderSummaryNumbers {
  const rawSubtotal = safeOrderAmount(stored.subtotal ?? fallbackLineSubtotal);
  const discountAmount = safeOrderAmount(stored.discountAmount);
  const legacyShipping = safeOrderAmount(stored.shippingFee);

  let subtotalAfterDiscount =
    stored.subtotalAfterDiscount != null
      ? safeOrderAmount(stored.subtotalAfterDiscount)
      : Math.max(0, rawSubtotal - discountAmount);

  if (legacyShipping > 0 && stored.subtotalAfterDiscount == null) {
    const storedFinal = safeOrderAmount(stored.finalTotal);
    if (storedFinal > subtotalAfterDiscount) {
      subtotalAfterDiscount = Math.max(0, storedFinal - legacyShipping);
    }
  } else if (stored.subtotalAfterDiscount == null && stored.finalTotal != null) {
    subtotalAfterDiscount = safeOrderAmount(stored.finalTotal);
  }

  return {
    rawSubtotal,
    subtotalAfterDiscount,
    discountAmount,
    finalTotal: subtotalAfterDiscount,
  };
}
