# Order & Payment Architecture Refactor

Production-safe, incremental migration for Aarah ecommerce. **Default behavior is unchanged** until `checkout.use-checkout-sessions=true`.

## Problem (before)

| Issue | Cause |
|-------|--------|
| Fake PENDING orders | `POST /api/orders` before payment |
| Duplicate orders | No idempotency; double-click / retry |
| Early stock reduction | Stock decremented in `createOrder` |
| Abandoned orders in history | Unpaid PENDING rows listed for customers |

## Target flow (Phase 3, feature-flagged)

```
Cart → Checkout Session (CS-*) → PayGlocal initiate → Hosted page
     → Webhook (verified) → Order + items + stock + cart clear → Order history
```

## Legacy flow (default, Phase 1 hardened)

```
Cart → POST /api/orders (idempotent) → PayGlocal → Webhook confirms → Cart clear
```

---

## Phase 1 — Hotfix (deployed with flag off)

### Backend

- **Idempotency**: `OrderIdempotencyService` reuses recent `PENDING` + unpaid order for same user + cart fingerprint / `idempotencyKey` (window: `checkout.idempotency-window-minutes`, default 30).
- **Fingerprint**: `OrderCartFingerprintService` (SHA-256 of cart lines + address + coupon).
- **Cleanup**: `AbandonedOrderCleanupScheduler` cancels stale unpaid `PENDING` orders via admin cancel path (restores stock).
- **Order history**: `GET /api/user/orders?includeIncomplete=false` (default) hides unpaid abandoned orders; admin APIs unchanged.
- **Logging**: order create, payment initiate, webhook, duplicate detection.

### Frontend

- `payment/page.tsx`: `payInFlightRef`, disabled Pay button, stable `aarah_checkout_idempotency_key` in sessionStorage.
- Fetches `GET /api/checkout/config` for session mode when enabled.

### Config (`application.properties`)

```properties
checkout.use-checkout-sessions=false
checkout.idempotency-window-minutes=30
checkout.abandoned-order-ttl-hours=24
checkout.abandoned-cleanup-cron=0 0 * * * *
checkout.defer-admin-notification-until-paid=false
```

---

## Phase 2 — PayGlocal confirmation

### Webhook

- `POST /api/payment/payglocal/webhook` (permitAll; optional `x-gl-webhook-secret`).
- **Idempotent** via `payment_webhook_events` unique `(gateway, event_id)`.
- Success → `PaymentConfirmationService.confirmPayment(merchantTxnId, gid)`.
- Failure → `markPaymentFailed`.

### Status API (return page)

- `GET /api/payment/status?reference={orderNumber|CS-*}` — **read-only**; does not confirm without webhook.
- `POST /api/payment/verify` — same read-only behavior (backward compatible path).

### Legacy order confirmation

- Webhook finds `ARH-*` order → `markOrderConfirmedAfterPayment` + clear cart.
- Already-success payments are no-ops.

---

## Phase 3 — Checkout sessions (feature flag)

### Tables

- `checkout_sessions`, `checkout_session_items`
- See `backend/src/main/resources/db/migration/V1__checkout_payment_refactor.sql`

### APIs

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/checkout/config` | Public: `{ useCheckoutSessions }` |
| POST | `/api/checkout/sessions` | Create/reuse session (no stock change) |
| POST | `/api/payment/create-order` | Body: `{ checkoutSessionId }` or `{ orderNumber }` |

### Fulfillment

- `OrderFulfillmentService.fulfillCheckoutSession` on webhook success for `CS-*`:
  - Create order + items, reduce stock, confirm, link session, redeem coupon.

### Session cleanup

- `CheckoutSessionCleanupScheduler` expires `OPEN` / `PAYMENT_PENDING` past `expires_at`.

### Enable in production

```bash
CHECKOUT_USE_SESSIONS=true
```

Also set `PAYGLOCAL_WEBHOOK_SECRET` and register webhook URL with PayGlocal.

---

## Files modified / added

### Backend (new packages)

- `checkout/` — entities, services, controllers, schedulers
- `order/service/OrderIdempotencyService.java`, `OrderCartFingerprintService.java`, `AbandonedOrderCleanup*`
- `payment/service/PaymentConfirmationService.java`
- `payment/controller/PayGlocalWebhookController.java`
- `payment/entity/PaymentWebhookEvent.java`

### Backend (modified)

- `OrderServiceImpl`, `Order`, `OrderRepository`, `OrderRequest`/`OrderResponse`
- `PaymentService`, `PayGlocalPaymentService`, `PaymentTransaction`
- `SecurityConfig`, `application.properties`

### Frontend

- `payment/page.tsx`, `payment/return/page.tsx`

---

## Rollback

1. Set `checkout.use-checkout-sessions=false` (or unset env).
2. Redeploy — legacy `POST /api/orders` + idempotency remains.
3. No tables dropped; new columns nullable.
4. Disable webhook in PayGlocal dashboard if needed; legacy orders still confirm manually via admin if required.

---

## Testing strategy

### Phase 1

1. Double-click Pay → single `ARH-*` reused (check logs: `Reusing pending order`).
2. Different cart → new order.
3. Wait past TTL → cleanup cancels order; stock restored.
4. Account orders: unpaid PENDING hidden; admin still sees all.

### Phase 2

1. Webhook duplicate payload → one order confirmation (check `payment_webhook_events`).
2. Return page polls `/api/payment/status` until SUCCESS after webhook.
3. Failed webhook status → order `FAILED`, not in visible history.

### Phase 3 (flag on)

1. Pay flow creates `CS-*`, no order until webhook.
2. Webhook success → order appears, cart empty, stock reduced once.
3. Expired session → cannot initiate payment.

---

## Order numbers (new format)

- **New orders**: `ARH-1000`, `ARH-1001`, … via `order_number_counter` table (PostgreSQL-safe pessimistic lock).
- **Legacy orders**: unchanged (`ARH-{timestamp}` etc.).
- Config: `order.number.prefix`, `order.number.start-value` (default `1000`).
- Migration: `db/migration/V2__order_number_sequence.sql`.

---

## PayGlocal Phase 2 — Callback + Status API (production confirmation)

### Flow

```
PayGlocal hosted checkout
  → PayGlocal redirects browser to merchantCallbackURL (= frontend /payment/return)
  → POST /api/payment/reconcile + Status API confirms order (backend /api/payment/payglocal/callback is optional S2S only)
  → GET /gl/v1/payments/{gid|muid}/status (x-gl-auth)
  → terminal status SENT_FOR_CAPTURE + amount match
  → confirm order (idempotent) + payment_transactions SUCCESS
  → browser optional 302 → /payment/return (polls GET /api/payment/status only)
```

Reconciliation job every 12 min heals missed callbacks.

### Success / failure mapping

| Category | PayGlocal statuses |
|----------|-------------------|
| SUCCESS | `SENT_FOR_CAPTURE` (+ legacy SUCCESS/PAID/CAPTURED) |
| FAILURE | `ABANDONED`, `CUSTOMER_CANCELLED`, `AUTHENTICATION_TIMEOUT`, `ISSUER_DECLINE`, `GENERAL_DECLINE`, `REQUEST_ERROR`, `SYSTEM_ERROR` |
| PENDING | `INPROGRESS` |

### Env (production)

| Variable | Purpose |
|----------|---------|
| `PAYGLOCAL_API_KEY` | Status API `x-gl-auth` |
| `PAYGLOCAL_MERCHANT_CALLBACK_URL` | `https://<api>/api/payment/payglocal/callback` |
| `PAYGLOCAL_MERCHANT_RETURN_URL` | `https://<frontend>/payment/return` |
| `APP_PUBLIC_API_URL` | Backend public base (callback default) |

Phase 1 JWE/JWS initiate crypto is unchanged.

Migration: `db/migration/V3__payment_transaction_phase2.sql`

### Local dev stabilization (no ngrok required)

- **Frontend** `/payment/return`: after ~15s of polling, auto `POST /api/payment/reconcile` once, then continue polling.
- **Backend profile** `dev` (`application-dev.properties`): reconciliation every 1 min, stale age 30s.
  - Run backend with `SPRING_PROFILES_ACTIVE=dev` (or `spring.profiles.active=dev`).
- **Required**: `PAYGLOCAL_API_KEY` for Status API (outbound; works on localhost).
- **Public callback** still needed for production S2S latency; local confirm uses reconcile + scheduler.

---

## Known limitations / follow-ups

1. **PayGlocal webhook secret** — optional `POST /api/payment/payglocal/webhook`; primary path is server callback + Status API.
2. **Legacy stock timing** — with sessions off, stock still decrements on order create; cleanup restores on cancel.
3. **Buy-now mode** — ensure cart/session includes buy-now lines before enabling sessions.
4. **Flyway** — project uses JPA `ddl-auto=update`; run `V1__*.sql` manually on production if not using auto-DDL.

---

## Before / after (customer-visible)

| | Before | After (Phase 1) | After (Phase 3 + flag) |
|---|--------|-----------------|------------------------|
| Pay click | New order each time | Reuse pending checkout | Session only |
| Failed payment | PENDING in history | Hidden / incomplete | No order row |
| Stock | Reduced at order create | Same (legacy) | Reduced at payment success |
