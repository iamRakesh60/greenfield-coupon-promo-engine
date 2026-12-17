# Coupon / Promo Code Redemption Engine

A promo service that never lets a code be redeemed more than its limit, or more
than once per user, however many requests arrive at once. A checkout service
calls it over HTTP, and a small React page exercises both.

```
browser :5173 ──> checkout-service :8082 ──HTTP──> promo-service :8081
        └──────────── live count (polling) ───────────────┘
```

## Running it

Needs Java 17+ and Node.js 22.12+. Gradle comes with the wrapper. Use three terminals:

```bash
cd backend && ./gradlew :promo-service:bootRun
cd backend && ./gradlew :checkout-service:bootRun
cd frontend && npm install && npm run dev
```

On Windows use `.\gradlew.bat`. Open http://localhost:5173, press **Create** to
make `SAVE50`, then **Send 50 at once**. Data is in memory, so a restart clears it.

## Tests

```bash
cd backend && ./gradlew test
cd frontend && npm test
```

The important one is
[`PromoRedemptionConcurrencyTest`](backend/promo-service/src/test/java/com/promoengine/promo/PromoRedemptionConcurrencyTest.java).
It releases 64 threads together and repeats each case 20 times:

| Attempts at once | Expected result |
|---|---|
| 1000 users, limit 100 | exactly 100 redeemed, 900 sold out |
| 1 user, 200 different orders | 1 redeemed, 199 already redeemed |
| 1 user, same order sent 200 times | 1 redeemed, 199 replayed, count is 1 |

With `synchronized` removed from `PromoCode.redeem`, the test fails, so it does
detect the race. The checkout tests use a stub promo service on a real socket to
cover timeout, retry, rejection and outage.

## API

**promo-service**

| Request | Success | Errors |
|---|---|---|
| `POST /promo-codes` `{code, maxRedemptions, active?}` | 201 | 400, 409 `CODE_ALREADY_EXISTS` |
| `GET /promo-codes/{code}` | 200 | 404 |
| `POST /promo-codes/{code}/redeem` `{userId, orderId}` | 201 new, 200 repeated | 400, 404, 409 `CODE_EXHAUSTED` / `ALREADY_REDEEMED` / `CODE_INACTIVE` |

**checkout-service**

| Request | Success | Errors |
|---|---|---|
| `POST /checkout` `{userId, orderId, promoCode}` | 200 | 400, promo's 404/409 passed through, 503 `PROMO_UNAVAILABLE` |

Errors look like `{"error": "CODE_EXHAUSTED", "message": "..."}`.

## Design decisions

**One lock per code.** Both limits must be checked and applied as a single step,
so `PromoCode.redeem` is `synchronized` on the code object. An `AtomicInteger`
would protect the total but not the once-per-user rule together with it. The
lock is per code, so a busy code does not slow down others, and nothing slow
happens while it is held. The count is the size of the redemptions map, so the
count and the records cannot disagree.

**Retries are safe.** If a redemption succeeds but the response is lost, the
caller must be able to ask again. The same user and order returns the original
redemption, even if the code has since sold out. `userId + orderId` already
identifies the attempt, so there is no separate idempotency key.

**The promo call is expected to fail sometimes.** It has a 500 ms connect
timeout and a 2 s read timeout, with one retry when there is no usable answer
(timeout, connection failure, 5xx). A 4xx is a decision, so it is passed on and
not retried. After the last failure checkout returns 503 and tells the caller to
reuse the same order id.

**Two processes instead of one.** A single app calling itself would use the same
request threads for both sides and could block itself under load. Separate
processes also make it easy to stop the promo service and see what checkout does.

**Spring Boot.** Validation, HTTP client timeouts and test support are built in,
and it is widely known, so the code is easy to hand over.

**Polling for the live count.** Every 2 seconds, and each poll waits for the
previous one. Only the newest request may update the store, so a late response
cannot bring back an old number.

## Assumptions

- Codes are case-insensitive.
- The once-per-user rule is permanent: there is no cancelling or refunding.
- Checkout fails if the code cannot be confirmed. Selling at full price instead
  would be a product decision.

## Known gaps

- **One promo instance only.** The lock lives in one JVM. With several instances
  the guarantee has to move to a database: a unique constraint on
  `(code, user_id)` and `UPDATE ... SET current = current + 1 WHERE code = ? AND
  current < max`, in one transaction.
- A code cannot be activated or deactivated after it is created.
- Order ids are not checked across users, and checkout does not store orders.
- No circuit breaker: during an outage each checkout still waits for its timeouts.
- The browser limits parallel connections per host, so "Send 50 at once" is less
  parallel than the backend test. The test is the proof, the button is a demo.

## If two teams owned these services

- An explicit `Idempotency-Key` header with a documented lifetime, so retry
  safety is part of the contract and not tied to the meaning of `orderId`.
- A versioned API with contract tests, since a change could break the other team.
- Service-to-service authentication, and admin endpoints kept off the public network.
- Reserve, confirm and release steps instead of one redeem, so a failed payment
  gives the redemption back.
- Agreed latency targets, with timeouts and a circuit breaker based on them, and
  a trace id passed through both services.

## With more time

Database-backed storage, the reserve/confirm flow, a circuit breaker, metrics on
rejections and timeouts, and server-sent events instead of polling.
