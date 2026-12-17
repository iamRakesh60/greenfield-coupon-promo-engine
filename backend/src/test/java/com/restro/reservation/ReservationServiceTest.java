package com.restro.reservation;

import com.restro.reservation.client.SmsNotificationClient;
import com.restro.reservation.model.Reservation;
import com.restro.reservation.model.WaitlistEntry;
import com.restro.reservation.service.ReservationService;
import com.restro.reservation.service.ReservationService.TableUnavailableException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class ReservationServiceTest {

    private static final long SHARMA = 1; // party of 2
    private static final long REDDY = 2;  // VIP party of 4
    private static final long KHAN = 4;   // party of 3

    // Same size as the pool the application uses.
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final CountDownLatch smsProviderAnswers = new CountDownLatch(1);

    @AfterEach
    void shutDown() {
        executor.shutdownNow();
    }

    @RepeatedTest(30)
    void onlyOneOfManySimultaneousReservationsWins() throws Exception {
        ReservationService service = serviceWithHungSms();
        Instant start = Instant.now();

        int confirmed = runTogether(16, () -> {
            try {
                service.confirmReservation(1, "party", start, start.plusSeconds(3600));
                return 1;
            } catch (TableUnavailableException e) {
                return 0;
            }
        });

        assertThat(confirmed).isEqualTo(1);
        assertThat(service.getAllReservations()).hasSize(1);
    }

    @Test
    void promotingAPartyOfTwoOrMoreCompletes() {
        ReservationService service = serviceWithHungSms();

        Reservation reservation = assertTimeoutPreemptively(Duration.ofSeconds(3),
                () -> service.promoteFromWaitlist(SHARMA, 1));

        assertThat(reservation.getPartyName()).isEqualTo("Sharma");
    }

    @Test
    void aHungSmsProviderDoesNotBlockOtherPromotions() {
        ReservationService service = serviceWithHungSms();

        assertTimeoutPreemptively(Duration.ofSeconds(3), () -> {
            service.promoteFromWaitlist(SHARMA, 1);
            service.promoteFromWaitlist(KHAN, 3);
            service.promoteFromWaitlist(REDDY, 4);
        });

        assertThat(service.getAllReservations()).hasSize(3);
    }

    @Test
    void promotionIsRefusedWhenTheTableIsAlreadyReserved() {
        ReservationService service = serviceWithHungSms();
        Instant now = Instant.now();
        service.confirmReservation(3, "Already here", now, now.plusSeconds(3600));

        assertTimeoutPreemptively(Duration.ofSeconds(3), () ->
                assertThatThrownBy(() -> service.promoteFromWaitlist(KHAN, 3))
                        .isInstanceOf(TableUnavailableException.class));

        assertThat(service.getWaitlistEntry(KHAN).getStatus()).isEqualTo("WAITING");
        assertThat(service.getTableById(3).isSeatingInProgress()).isFalse();
    }

    @Test
    void seatingStaysInProgressUntilTheHostMarksThePartySeated() {
        ReservationService service = serviceWithHungSms();

        assertTimeoutPreemptively(Duration.ofSeconds(3), () -> service.promoteFromWaitlist(SHARMA, 1));

        assertThat(service.getTableById(1).isSeatingInProgress()).isTrue();

        service.markSeated(1);
        assertThat(service.getTableById(1).isSeatingInProgress()).isFalse();
    }

    @Test
    void waitlistPutsVipsFirstThenLargerPartiesThenLongestWaiting() {
        assertThat(serviceWithHungSms().getWaitlistOrdered()).extracting(WaitlistEntry::getPartyName)
                .containsExactly("Patel (VIP)", "Reddy (VIP)", "Iyer", "Khan", "Sharma");
    }

    private ReservationService serviceWithHungSms() {
        return new ReservationService(executor, new SmsNotificationClient(null, "unused") {
            @Override
            public void notifyParty(long partyId) {
                try {
                    smsProviderAnswers.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
    }

    private static int runTogether(int threads, Callable<Integer> action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch ready = new CountDownLatch(threads);
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> results = IntStream.range(0, threads).mapToObj(i -> pool.submit(() -> {
                ready.countDown();
                start.await();
                return action.call();
            })).toList();
            ready.await();
            start.countDown();
            int total = 0;
            for (Future<Integer> result : results) {
                total += result.get();
            }
            return total;
        } finally {
            pool.shutdownNow();
        }
    }
}
