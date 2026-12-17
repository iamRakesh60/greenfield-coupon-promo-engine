# Debugging Exercise: Restaurant Table Reservation & Waitlist is Misbehaving

**Time-box:** 4-5 hours. You will very likely not fix everything — that's
expected. Prioritize, document your reasoning, and be explicit about what
you didn't get to and why.

## Context

You've joined as tech lead on a **Restaurant Table Reservation & Waitlist**
system — a Java/Spring Boot backend and React/Redux frontend used by hosts
to seat walk-ins, manage reservations, and run the waitlist.

The previous engineer moved on. Support has been filing bug reports for
weeks. Your job: read the (unfamiliar) codebase, reproduce and root-cause
as many of the following as you can, and fix them — without doing a full
rewrite.

## Reported symptoms

1. "We had two reservations both get confirmed for the same table at
   overlapping times." (Concurrency)
2. "Confirming waitlist promotions for a party of 2+ people just hangs."
   (Concurrency)
3. "The 'seating in progress' indicator on the host screen clears itself
   almost immediately, before the party has actually been seated - so
   the host screen can't trust it." (Concurrency)
4. "Large parties and VIP reservations are getting bumped down the
   waitlist instead of prioritized." (Business logic)
5. "The 'reserve table' button always shows success, even when the table
   turned out to be unavailable." (REST)
6. "The reservation list skips entries on busy nights, and some pages
   error out." (REST)
7. "When the SMS notification service was slow, the entire host podium
   screen froze for everyone." (Microservices/resilience)
8. "The waitlist screen is empty right after it loads, even though the
   request clearly returned data." (React/Redux)
9. "A party's estimated wait time sometimes flips back to an old number,
   or shows a different party's wait time." (Redux)
10. "If I switch which party I'm viewing, it keeps refreshing the previous
    party's wait time in the background." (React)

## What to deliver

For each issue: **root cause**, a scoped **fix**, **how you verified it**,
and your judgment of **severity/impact**. Write these up in a
`BUGS_FOUND.md`.

## What we're evaluating

Ability to navigate unfamiliar code quickly, correct root-causing across
concurrency/REST/React/Redux issues, judgment about what to fix vs. flag
given the time-box, quality and minimality of fixes, communication.

## Out of scope

Don't rewrite the app in a different framework/library, don't add
authentication, a real database, or CI/CD. Cosmetic UI changes aren't the
point.
