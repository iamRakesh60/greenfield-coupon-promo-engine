# Restaurant Table Reservation & Waitlist — Debugging Exercise

See `PROBLEM_DEFINITION.md` for the candidate-facing brief (reported
symptoms, what to deliver, scope).

## Prerequisites

- Java 25+
- Gradle 9+ (or use the included `./gradlew` wrapper)
- Node.js 24+ and npm

## Quick start

```bash
./start.sh
```

Runs the backend and frontend together (Ctrl+C stops both). Or run them
separately with `./start-backend.sh` / `./start-frontend.sh`.

## Running the backend

```bash
cd backend
./gradlew bootRun
```

The backend starts on `http://localhost:8080` with an in-memory set of 6
seeded tables and 5 seeded waitlist entries (no database required). Key
endpoints:

- `GET /api/tables` — all tables
- `GET /api/tables/{id}` — single table (includes seating-in-progress flag)
- `POST /api/tables/{id}/seated` — host confirms the party is seated, which
  clears the seating-in-progress flag
- `GET /api/reservations?page=1&size=10` — paginated reservation list
  (page is documented as 1-based)
- `POST /api/reservations` — body
  `{ "tableId": 1, "partyName": "Sharma", "startTime": "...", "endTime": "..." }`
- `GET /api/waitlist` — waitlist ordered by priority
- `POST /api/waitlist/{id}/promote` — body `{ "tableId": 3 }`
- `GET /api/waitlist/{id}/wait-time` — estimated wait in minutes
- `GET /internal/sms-notify/{partyId}` — mock SMS provider with variable
  (occasionally very high) latency (pass `?latencyMs=500` to force a
  specific delay)

## Running the frontend

```bash
cd frontend
npm install
npm run dev
```

The frontend starts on `http://localhost:5173` (Vite) and proxies `/api`
and `/internal` requests to the backend on port 8080. `npm start` is
aliased to the same command if you prefer that invocation.

Open `http://localhost:5173` once both processes are running. The page
has:

- A waitlist panel (promote a party to a table, or select one to watch)
- A wait-time watcher panel that polls a selected waitlist entry's
  estimated wait on an interval, and updates when you select a different
  entry

## Notes

- Everything is in-memory; restarting the backend resets all state.
- No authentication, database, or CI is included — that's intentionally
  out of scope for this exercise.
