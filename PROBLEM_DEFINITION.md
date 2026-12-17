# Greenfield Exercise: Coupon / Promo Code Redemption Engine

**Time-box:** 4-5 hours. Not meant to be fully polished — document what
you'd do with more time.

## Context

You're building a promo-code service used by a checkout flow: marketing
creates a code with a maximum number of redemptions and per-user limits;
checkout calls this service to validate and redeem a code at the moment of
purchase.

## What to build

1. **A backend REST service** (Java; any framework — tell us what and why).
2. **A React + Redux frontend** simulating a simple cart/checkout page that
   exercises the API.

### Domain model

- **PromoCode**: code, maxRedemptions, currentRedemptions, active.
- **Redemption**: code, userId, orderId, redeemedAt.

### Required functionality

- `POST /promo-codes` — admin creates a code with a redemption limit.
- `POST /promo-codes/{code}/redeem` — body includes userId + orderId.
  Must enforce **two constraints atomically under concurrent load**:
  (1) total redemptions never exceeds `maxRedemptions`, and (2) a given
  user can redeem a given code at most once. A naive
  read-count-then-increment implementation will violate (1) under
  concurrency — this is the core of the exercise.
- `GET /promo-codes/{code}` — current redemption count / remaining.
- Model this as two logical services even if you run one process: a
  "cart/checkout" caller and a "promo" service it calls over HTTP, so there
  is a real network boundary between "decide to redeem" and "the promo
  service's own consistency guarantee." Explain in your README what you'd
  change if these were genuinely two services owned by different teams
  (e.g. idempotency keys for retries).
- **Correctness under concurrency**: write a test firing far more
  concurrent redemption attempts than `maxRedemptions` allows and proving
  the final count is exactly `maxRedemptions`, not more.

### Frontend

- A page to view a code's remaining redemptions live.
- A "redeem" button a candidate can click rapidly (or a script can hit
  concurrently) to demonstrate the guarantee holds.

## What we're evaluating

Concurrency correctness on a shared counter with a hard cap (a very common
real-world bug source), REST/idempotency thinking around the
service-to-service boundary, React/Redux state for a live counter, code
quality & targeted tests, pragmatism, communication (README).

## Deliverables

Git repo (zipped or linked), README, tests.

## Out of scope

Auth, a real database, a real cart/checkout system, CI/CD, polished UI.
