package com.restro.reservation.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Stand-in for the real SMS provider. Real-world SMS gateways don't
 * always respond quickly, so this simulates variable network/processing
 * latency (and occasionally a slow outage-like delay).
 */
@RestController
@RequestMapping("/internal/sms-notify")
public class SmsMockController {

    @Value("${sms.notify.min-latency-ms:100}")
    private long minLatencyMs;

    @Value("${sms.notify.max-latency-ms:8000}")
    private long maxLatencyMs;

    @GetMapping("/{partyId}")
    public SmsNotifyResponse notify(@PathVariable long partyId,
                                     @RequestParam(required = false) Long latencyMs) {
        long latency = latencyMs != null
                ? latencyMs
                : ThreadLocalRandom.current().nextLong(minLatencyMs, maxLatencyMs + 1);
        try {
            Thread.sleep(latency);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return new SmsNotifyResponse(partyId, true, latency);
    }

    public record SmsNotifyResponse(long partyId, boolean sent, long latencyMs) {
    }
}
