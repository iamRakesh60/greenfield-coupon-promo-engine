package com.restro.reservation.service;

import com.restro.reservation.client.SmsNotificationClient;
import com.restro.reservation.model.Reservation;
import com.restro.reservation.model.Table;
import com.restro.reservation.model.WaitlistEntry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ReservationService {

    private final Map<Long, Table> tables = new ConcurrentHashMap<>();
    private final Map<Long, Reservation> reservations = new ConcurrentHashMap<>();
    private final Map<Long, WaitlistEntry> waitlist = new ConcurrentHashMap<>();

    private final AtomicLong reservationIdSeq = new AtomicLong(1);
    private final AtomicLong waitlistIdSeq = new AtomicLong(1);

    private final ExecutorService sharedExecutor;
    private final SmsNotificationClient smsNotificationClient;

    @Autowired
    public ReservationService(ExecutorService sharedExecutor, SmsNotificationClient smsNotificationClient) {
        this.sharedExecutor = sharedExecutor;
        this.smsNotificationClient = smsNotificationClient;
        seedData();
    }

    private void seedData() {
        tables.put(1L, new Table(1, 2));
        tables.put(2L, new Table(2, 2));
        tables.put(3L, new Table(3, 4));
        tables.put(4L, new Table(4, 4));
        tables.put(5L, new Table(5, 6));
        tables.put(6L, new Table(6, 8));

        addWaitlistEntry("Sharma", 2, false, 0, Instant.now().minus(30, ChronoUnit.MINUTES));
        addWaitlistEntry("Reddy (VIP)", 4, true, 5, Instant.now().minus(20, ChronoUnit.MINUTES));
        addWaitlistEntry("Iyer", 6, false, 0, Instant.now().minus(15, ChronoUnit.MINUTES));
        addWaitlistEntry("Khan", 3, false, 0, Instant.now().minus(10, ChronoUnit.MINUTES));
        addWaitlistEntry("Patel (VIP)", 8, true, 5, Instant.now().minus(5, ChronoUnit.MINUTES));
    }

    private void addWaitlistEntry(String partyName, int partySize, boolean vip, int priorityBoost, Instant joinedAt) {
        WaitlistEntry entry = new WaitlistEntry(
                waitlistIdSeq.getAndIncrement(), partyName, partySize, vip, priorityBoost, joinedAt, "WAITING");
        waitlist.put(entry.getId(), entry);
    }

    public List<Table> getAllTables() {
        List<Table> all = new ArrayList<>(tables.values());
        all.sort(Comparator.comparingLong(Table::getId));
        return all;
    }

    public Table getTableById(long id) {
        Table t = tables.get(id);
        if (t == null) {
            throw new NoSuchElementException("Table not found: " + id);
        }
        return t;
    }

    /**
     * True when no CONFIRMED reservation on this table overlaps the
     * requested window.
     */
    public boolean isTableAvailable(long tableId, Instant startTime, Instant endTime) {
        for (Reservation r : reservations.values()) {
            if (r.getTableId() != tableId) {
                continue;
            }
            if (!"CONFIRMED".equals(r.getStatus())) {
                continue;
            }
            boolean overlaps = startTime.isBefore(r.getEndTime()) && endTime.isAfter(r.getStartTime());
            if (overlaps) {
                return false;
            }
        }
        return true;
    }

    /**
     * Confirms a reservation for a table/time window if it's free.
     *
     * The availability check and the confirming write are two separate
     * steps against shared state (the `reservations` map), with no lock
     * around the combined check+reserve. Two concurrent requests for the
     * same table/overlapping window can both pass the availability check
     * before either has written its reservation, so both get confirmed.
     */
    public Reservation confirmReservation(long tableId, String partyName, Instant startTime, Instant endTime) {
        getTableById(tableId); // 404s if the table doesn't exist

        if (!isTableAvailable(tableId, startTime, endTime)) {
            throw new TableUnavailableException("Table " + tableId + " is not available for the requested window");
        }

        Reservation reservation = new Reservation(
                reservationIdSeq.getAndIncrement(), tableId, partyName, startTime, endTime, "CONFIRMED");
        reservations.put(reservation.getId(), reservation);
        return reservation;
    }

    public List<Reservation> getAllReservations() {
        List<Reservation> all = new ArrayList<>(reservations.values());
        all.sort(Comparator.comparing(Reservation::getStartTime));
        return all;
    }

    /**
     * Pagination is 1-based: page=1 is the first page.
     */
    public List<Reservation> getReservationsPage(int page, int size) {
        List<Reservation> all = getAllReservations();
        int fromIndex = page * size;
        int toIndex = Math.min(fromIndex + size, all.size());
        return all.subList(fromIndex, toIndex);
    }

    /**
     * Ordered by priority: VIP first, then larger parties, then who's
     * been waiting longest.
     *
     * Sorts by `joinedAt` only, and subtracts `priorityBoost` instead of
     * adding it — so a positive boost makes a party's effective wait
     * *longer*, pushing VIPs and (via priorityBoost also standing in for
     * "large party") bigger parties further down the list instead of up.
     */
    public List<WaitlistEntry> getWaitlistOrdered() {
        List<WaitlistEntry> waiting = new ArrayList<>();
        for (WaitlistEntry e : waitlist.values()) {
            if ("WAITING".equals(e.getStatus())) {
                waiting.add(e);
            }
        }
        waiting.sort(Comparator.comparing(e -> e.getJoinedAt().minusSeconds(e.getPriorityBoost() * 60L)));
        return waiting;
    }

    public WaitlistEntry getWaitlistEntry(long id) {
        WaitlistEntry e = waitlist.get(id);
        if (e == null) {
            throw new NoSuchElementException("Waitlist entry not found: " + id);
        }
        return e;
    }

    /**
     * Promotes a waitlisted party: finds an available table, notifies the
     * party by SMS, marks the table's seating flag, and confirms.
     *
     * For parties of 3+, this fans out one sub-task per party member onto
     * the shared executor (simulating per-seat prep steps), and each of
     * those sub-tasks itself submits a table-availability check to the
     * *same* shared executor and blocks on its result. With a
     * fixed-size-2 pool, two member tasks alone are enough to occupy both
     * worker threads, and their nested availability-check sub-tasks then
     * sit in the queue forever waiting for a thread that will never free
     * up (the outer tasks are themselves blocked waiting on those
     * sub-tasks) - classic thread-pool self-deadlock.
     */
    public Reservation promoteFromWaitlist(long waitlistId, long tableId) {
        WaitlistEntry entry = getWaitlistEntry(waitlistId);
        Table table = getTableById(tableId);

        List<Future<Boolean>> memberTasks = new ArrayList<>();
        for (int i = 0; i < entry.getPartySize(); i++) {
            Future<Boolean> memberTask = sharedExecutor.submit(() -> {
                Future<Boolean> availabilityCheck = sharedExecutor.submit(
                        () -> isTableAvailable(tableId, Instant.now(), Instant.now().plus(90, ChronoUnit.MINUTES)));
                return availabilityCheck.get();
            });
            memberTasks.add(memberTask);
        }

        for (Future<Boolean> memberTask : memberTasks) {
            try {
                memberTask.get();
            } catch (InterruptedException | ExecutionException e) {
                throw new RuntimeException("Promotion failed for waitlist entry " + waitlistId, e);
            }
        }

        table.setSeatingInProgress(true);

        // Fire-and-forget SMS notification, submitted to the same shared
        // pool as everything else and called through a plain RestTemplate
        // with no timeout configured - a slow/hung SMS mock ties up a
        // worker thread indefinitely.
        sharedExecutor.submit(() -> smsNotificationClient.notifyParty(entry.getId()));

        // Cleared right after handing the seating work off, not when
        // seating actually completes - so the flag can read "true" for a
        // while, or (as here) get cleared before the party is actually
        // walked to the table.
        table.setSeatingInProgress(false);

        entry.setStatus("SEATED");

        Instant start = Instant.now();
        Instant end = start.plus(90, ChronoUnit.MINUTES);
        Reservation reservation = new Reservation(
                reservationIdSeq.getAndIncrement(), tableId, entry.getPartyName(), start, end, "CONFIRMED");
        reservations.put(reservation.getId(), reservation);
        return reservation;
    }

    public int estimateWaitMinutes(long waitlistId) {
        WaitlistEntry entry = getWaitlistEntry(waitlistId);
        long position = getWaitlistOrdered().stream().takeWhile(e -> e.getId() != entry.getId()).count();
        return (int) (position * 12 + 5);
    }

    public static class NoSuchElementException extends RuntimeException {
        public NoSuchElementException(String message) {
            super(message);
        }
    }

    public static class TableUnavailableException extends RuntimeException {
        public TableUnavailableException(String message) {
            super(message);
        }
    }
}
