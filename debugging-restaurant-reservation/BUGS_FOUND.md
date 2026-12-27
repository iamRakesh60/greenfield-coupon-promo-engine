# Bugs Found

All ten reported symptoms were reproduced on the original code, traced to a root
cause and fixed. Each fix is its own commit, except that 1 and 2 share one.

| # | Symptom | Root cause | Severity |
|---|---|---|---|
| 2 | Promotion hangs for parties of 2+ | Nested tasks deadlock a two-thread pool | Critical |
| 7 | Slow SMS freezes the podium | No timeout, and SMS shares that same pool | Critical |
| 1 | Table double-booked | Check and write are not atomic; promotion ignores the check | Critical |
| 5 | Reserve always says success | Every exception becomes `success: true` | High |
| 8 | Waitlist empty after loading | Reducer reassigns `state` | High |
| 4 | VIPs and large parties not prioritised | Sort ignores VIP status and party size | High |
| 3 | Seating indicator clears at once | Flag set and cleared in the same call | Medium |
| 6 | Reservation list skips and errors | 1-based page used as 0-based, no bounds check | Medium |
| 9 | Wait time flips or shows another party | Last response to arrive wins | Medium |
| 10 | Old party keeps refreshing | `useEffect` has no dependencies | Medium |

**Shared cause: 2 and 7.** One two-thread pool ran the promotion steps and the SMS
calls, and requests waited on it. Promotions could block themselves, and slow SMS
calls could block promotions. Requests no longer wait on any pool.

**Order of work.** First what stops service or corrupts bookings (2, 7, 1), then
what misleads the host (5, 8, 4), then the rest.

## How to run the checks

```bash
cd backend && ./gradlew test     # 41 tests
cd frontend && npm install && npm test   # 5 tests
```

I wrote the backend tests first and ran them on the original code: 22 of 41
failed. All pass now. The frontend tests all failed before and pass now. I also
checked the UI in a real browser before and after.

**Not verified:** this machine has Java 17, so I ran everything with the source
level overridden to 17 from outside the repository. `build.gradle` still targets
25 and I have not built it on 25. The code uses no version-specific features.

---

## 1. Double-booked tables

**Root cause.** `ReservationService.confirmReservation` checked availability and
then wrote the reservation as two separate steps, so two requests could both pass
the check. There was also a second way in: `promoteFromWaitlist` ran the check but
threw its result away, so it booked the table even when it was taken.

**Fix.** The check and the write run inside `synchronized (table)`. The lock is per
table, so other tables are not held up. Promotion now uses the same method, and
the endpoint returns 409 when the table is taken.

**Verified.** 16 threads reserve the same window, repeated 30 times. Before: 11 of 30
runs confirmed two or three reservations. After: always exactly one. Another test
covers promotion onto a reserved table.

**Severity: critical.** Two parties arrive for one table.

## 2. Promotion hangs for parties of 2+

**Root cause.** Each party member became a task on a two-thread pool, and each task
submitted another task to the same pool and waited for it. With two members, both
threads are waiting for work that can never start. The comment in the code said
3+, but 2 is enough.

**Fix.** Removed the per-member tasks. They all ran the same check, so one check under
the table lock does the job. A larger pool would only need a larger party to hang.

**Verified.** Promoting a party of 2 timed out before and completes now.

**Severity: critical.** Every seeded party has 2 or more people, so promotion never
worked, and the pool stayed blocked until a restart.

## 3. Seating indicator clears itself

**Root cause.** `promoteFromWaitlist` set the flag to `true` and then to `false` a
few lines later. Nothing in the system knew when the party was actually seated.

**Fix.** Promotion leaves the flag on. The new `POST /api/tables/{id}/seated` clears
it, and the host screen shows "seating in progress" with a **Party seated** button.

**Alternative considered.** Clearing it when the SMS call finishes needs no new
endpoint, but a sent message does not mean the party is at the table, so the
indicator would still be wrong.

**Verified.** Test: the flag is on after promotion and off after the seated call.
Same sequence checked in the browser.

**Severity: medium.** Misleading, but no data is lost.

## 4. VIPs and large parties not prioritised

**Root cause.** The sort used only the join time, adjusted by `priorityBoost`. It never
looked at `vip` or `partySize`. The old comment blamed a wrong sign, but that was
incorrect: subtracting the boost does move a party up, just by five minutes.
Flipping the sign would have made it worse.

**Fix.** Sort by VIP, then party size (largest first), then join time, which is the
order the method's own documentation describes.

**Verified.** Before: Sharma, Reddy (VIP), Iyer, Khan, Patel (VIP). After: Patel
(VIP, 8), Reddy (VIP, 4), Iyer (6), Khan (3), Sharma (2).

**Severity: high.** The main rule of the waitlist was not applied. `priorityBoost` is
no longer used for ordering; only VIPs had one.

## 5. Reserve always shows success

**Root cause.** `ReservationController.reserve` caught every exception and returned 200
with `success: true`.

**Fix.** 409 when the table is taken, 404 when it does not exist, 400 when the times
are missing or reversed, all with `success: false` and a message. A successful
response is unchanged.

**Verified.** API tests for each case. All returned 200 before.

**Severity: high.** Hosts promise tables that were never booked.

## 6. Reservation list skips entries and errors

**Root cause.** The API is 1-based but the code used `page * size`, so page 1 skipped
the first `size` entries. A page past the end made `subList` throw.

**Fix.** Uses `(page - 1) * size`, limited to the list size, so a page past the end is
empty. A page or size below 1 returns 400. Reservations with the same start time
are ordered by id, so they cannot move between pages.

**Verified.** API test reads every page of five reservations, plus pages past the end.

**Severity: medium.** Reservations look missing, but the data is intact.

## 7. Slow SMS freezes the podium

**Root cause.** The `RestTemplate` had no timeouts, so a hung provider held a thread
forever. SMS used the same two threads that promotion requests waited on, so two
slow messages blocked every promotion.

**Fix.** Requests no longer wait on the pool (see 2), and it now does SMS only. Calls
have a 1 s connect and 10 s read timeout, both configurable. 10 s is above the
provider's 8 s worst case, so slow but successful messages are not cut off.
Failures are logged; before, they disappeared.

**Verified.** Three promotions complete while the SMS provider never answers. A
second test shows the call gives up on a server that accepts but never replies.

**Severity: critical.** One slow third party stopped promotions for everyone.

## 8. Waitlist empty after loading

**Root cause.** The reducer did `state = action.payload`. That only changes the local
variable, so Immer saw no change and the list stayed empty.

**Fix.** `state.list = action.payload`.

**Verified.** Reducer test. In the browser the table was empty before and shows all
five parties now.

**Severity: high.** The main screen was unusable.

## 9. Wait time flips back or shows another party

**Root cause.** Every response was written to the store, whatever party it was for and
whenever it was requested, so a late one replaced newer data.

**Fix.** The store remembers the newest request and ignores all others. Switching party
clears the old estimate. A poll is skipped while one for the same party is still
running; without that, responses slower than the 3 s interval would always be
outdated and the number would never update.

**Verified.** Reducer tests for a late response from another party and for switching
away and back, plus a store test for overlapping polls.

**Severity: medium.** Hosts may quote the wrong wait.

## 10. Old party keeps refreshing

**Root cause.** The effect in `WaitTimeWatcher` had an empty dependency list, so its
timer kept the first party's id.

**Fix.** Dependencies are now `[dispatch, waitlistId]`. The existing cleanup stops the
old timer.

**Verified.** In the browser, after switching from party 1 to 4. Before: requests kept
going to 1. After: only to 4.

**Severity: medium.** Makes 9 worse and adds needless traffic.

---

## Small changes the fixes needed

- Promotion can now return 409, so the UI shows an error when it is refused.
- The waitlist reloads after a promotion, so the promoted party leaves the list.

## Noticed but not changed

Outside the reported symptoms, so left alone:

- **The same party can be promoted twice** onto two different tables. Promotion
  should check that the entry is still `WAITING`. I would fix this next.
- **Table capacity is not checked**: a party of 8 can be given a table for 2.
- **Small parties may wait a long time**, because larger ones always go first. This
  is a product decision.
- **Status becomes `SEATED` at promotion**, though a `PROMOTED` status exists.
- **The wait estimate is wrong for a party that is no longer waiting**; it is
  counted as if at the end of the list.
- **A failed SMS is only logged**, not retried.
- **`npm audit` reports issues** in the development tools. Fixing all of them needs a
  major version upgrade.
