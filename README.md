# Coupon / Promo Code Redemption Engine

A promo code can never be redeemed more than its limit, or more than once per
user, even when many requests arrive at once.

```
React page :5173 -> checkout-service :8082 -> promo-service :8081
```

## Setup

Needs Java 17+ and Node.js 22.12+. Use three terminals (`.\gradlew.bat` on Windows):

```bash
cd backend && ./gradlew :promo-service:bootRun
cd backend && ./gradlew :checkout-service:bootRun
cd frontend && npm install && npm run dev
```

Open http://localhost:5173, press **Create**, then **Send 50 at once**.

## Tests

```bash
cd backend && ./gradlew test
cd frontend && npm test
```

`PromoRedemptionConcurrencyTest` sends 1000 users at a code with a limit of 100
and checks that exactly 100 succeed.

## API

| Request | Success | Errors |
|---|---|---|
| `POST /promo-codes` | 201 | 400, 409 |
| `GET /promo-codes/{code}` | 200 | 404 |
| `POST /promo-codes/{code}/redeem` | 201, or 200 if repeated | 400, 404, 409 |
| `POST /checkout` | 200 | 400, 404, 409, 503 |

## Design decisions

- **Spring Boot:** validation, HTTP client and test support are built in.
- **One lock per code:** both limits are checked and saved in one step, and a
  busy code does not slow down others.
- **Safe retries:** the same user and order returns the first result and is
  counted once.
- **Timeouts:** checkout waits up to 2 s for promo, retries once, then returns 503.
- **Polling:** the page refreshes the count every 2 seconds.

## Known gaps

- Data is in memory, so a restart clears it.
- The limit holds for one promo instance only. Several would need a database with
  a unique `(code, user_id)` and an atomic update.
- A redemption cannot be cancelled or refunded.

## If two teams owned these services

An `Idempotency-Key` header, a versioned API with contract tests, and
authentication between the services.

## With more time

A database, reserve/confirm steps around payment, a circuit breaker and metrics.
