package com.promoengine.checkout;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs checkout against a stub promo service on a real socket, so timeouts are real too. */
@SpringBootTest(properties = {"promo.read-timeout=300ms", "promo.max-attempts=2"})
@AutoConfigureMockMvc
class CheckoutApiTest {

    private record Reply(int status, String body, long delayMs) {
    }

    private static final Reply REDEEMED = new Reply(201,
            "{\"code\":\"SAVE50\",\"userId\":\"u1\",\"orderId\":\"o1\",\"redeemedAt\":\"2026-01-01T00:00:00Z\"}", 0);

    private static final Queue<Reply> replies = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger calls = new AtomicInteger();
    private static final ExecutorService stubThreads = Executors.newCachedThreadPool();
    private static HttpServer promoStub;

    @Autowired
    private MockMvc mvc;

    @DynamicPropertySource
    static void startStub(DynamicPropertyRegistry registry) throws IOException {
        promoStub = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        promoStub.setExecutor(stubThreads);
        promoStub.createContext("/promo-codes/SAVE50/redeem", exchange -> {
            calls.incrementAndGet();
            Reply reply = replies.remove();
            try {
                Thread.sleep(reply.delayMs());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            byte[] body = reply.body().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(reply.status(), body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        promoStub.start();
        registry.add("promo.base-url", () -> "http://127.0.0.1:" + promoStub.getAddress().getPort());
    }

    @AfterAll
    static void stopStub() {
        promoStub.stop(0);
        stubThreads.shutdownNow();
    }

    @BeforeEach
    void reset() {
        replies.clear();
        calls.set(0);
    }

    @Test
    void appliesTheCode() throws Exception {
        replies.add(REDEEMED);
        checkout().andExpect(status().isOk()).andExpect(jsonPath("$.promoCode").value("SAVE50"));
        assertThat(calls).hasValue(1);
    }

    @Test
    void passesARejectionThroughWithoutRetrying() throws Exception {
        replies.add(new Reply(409, "{\"error\":\"CODE_EXHAUSTED\",\"message\":\"none left\"}", 0));
        checkout().andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("CODE_EXHAUSTED"));
        assertThat(calls).hasValue(1);
    }

    @Test
    void retriesAfterATimeout() throws Exception {
        replies.add(new Reply(201, REDEEMED.body(), 1000));
        replies.add(new Reply(200, REDEEMED.body(), 0));
        checkout().andExpect(status().isOk());
        assertThat(calls).hasValue(2);
    }

    @Test
    void reportsUnavailableWhenEveryAttemptFails() throws Exception {
        replies.add(new Reply(500, "{}", 0));
        replies.add(new Reply(201, REDEEMED.body(), 1000));
        checkout().andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("PROMO_UNAVAILABLE"));
        assertThat(calls).hasValue(2);
    }

    @Test
    void rejectsInvalidInputWithoutCallingPromo() throws Exception {
        mvc.perform(post("/checkout").contentType(MediaType.APPLICATION_JSON).content("{\"userId\":\"u1\"}"))
                .andExpect(status().isBadRequest());
        assertThat(calls).hasValue(0);
    }

    private ResultActions checkout() throws Exception {
        return mvc.perform(post("/checkout").contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"u1\",\"orderId\":\"o1\",\"promoCode\":\"SAVE50\"}"));
    }
}
