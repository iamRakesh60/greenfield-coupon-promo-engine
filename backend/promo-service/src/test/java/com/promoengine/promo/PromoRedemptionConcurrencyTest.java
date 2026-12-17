package com.promoengine.promo;

import com.promoengine.promo.exception.PromoException;
import com.promoengine.promo.exception.PromoException.Reason;
import com.promoengine.promo.repository.PromoCodeRepository;
import com.promoengine.promo.service.PromoService;
import org.junit.jupiter.api.RepeatedTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Repeated because a race that only shows up sometimes can slip past a single run. */
class PromoRedemptionConcurrencyTest {

    private static final int THREADS = 64;

    private final PromoService service = new PromoService(new PromoCodeRepository());

    @RepeatedTest(20)
    void neverExceedsTheCapWhenManyUsersRedeemAtOnce() throws Exception {
        service.create("CAP", 100, true);

        Map<String, Long> outcomes = runConcurrently(1000, i -> redeem("user-" + i, "order-" + i));

        assertThat(outcomes).containsOnly(
                Map.entry("REDEEMED", 100L), Map.entry(Reason.CODE_EXHAUSTED.name(), 900L));
        assertThat(service.get("CAP").getCurrentRedemptions()).isEqualTo(100);
    }

    @RepeatedTest(20)
    void oneUserWithDifferentOrdersRedeemsOnlyOnce() throws Exception {
        service.create("CAP", 100, true);

        Map<String, Long> outcomes = runConcurrently(200, i -> redeem("same-user", "order-" + i));

        assertThat(outcomes).containsOnly(
                Map.entry("REDEEMED", 1L), Map.entry(Reason.ALREADY_REDEEMED.name(), 199L));
        assertThat(service.get("CAP").getCurrentRedemptions()).isEqualTo(1);
    }

    @RepeatedTest(20)
    void retriesOfOneOrderAllSucceedButCountOnce() throws Exception {
        service.create("CAP", 100, true);

        Map<String, Long> outcomes = runConcurrently(200, i -> redeem("same-user", "same-order"));

        assertThat(outcomes).containsOnly(Map.entry("REDEEMED", 1L), Map.entry("REPLAYED", 199L));
        assertThat(service.get("CAP").getCurrentRedemptions()).isEqualTo(1);
    }

    private String redeem(String userId, String orderId) {
        try {
            return service.redeem("CAP", userId, orderId).replayed() ? "REPLAYED" : "REDEEMED";
        } catch (PromoException e) {
            return e.getReason().name();
        }
    }

    /** Holds every worker at a latch so they hit the service together, then counts the outcomes. */
    private static Map<String, Long> runConcurrently(int attempts, IntFunction<String> action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            CountDownLatch ready = new CountDownLatch(THREADS);
            CountDownLatch start = new CountDownLatch(1);
            List<Future<String>> futures = new ArrayList<>();
            for (int i = 0; i < attempts; i++) {
                int attempt = i;
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return action.apply(attempt);
                }));
            }
            ready.await();
            start.countDown();

            List<String> outcomes = new ArrayList<>();
            for (Future<String> future : futures) {
                outcomes.add(future.get());
            }
            return outcomes.stream().collect(Collectors.groupingBy(o -> o, Collectors.counting()));
        } finally {
            pool.shutdownNow();
        }
    }
}
