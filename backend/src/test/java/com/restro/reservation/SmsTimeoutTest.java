package com.restro.reservation;

import com.restro.reservation.client.SmsNotificationClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

@SpringBootTest(properties = "sms.notify.read-timeout=300ms")
class SmsTimeoutTest {

    @Autowired
    private RestTemplate restTemplate;

    @Test
    void aProviderThatNeverAnswersIsGivenUpOn() throws Exception {
        // Accepts connections but never replies.
        try (ServerSocket silent = new ServerSocket(0, 10, InetAddress.getLoopbackAddress())) {
            SmsNotificationClient client =
                    new SmsNotificationClient(restTemplate, "http://127.0.0.1:" + silent.getLocalPort());

            assertTimeoutPreemptively(Duration.ofSeconds(3), () ->
                    assertThatThrownBy(() -> client.notifyParty(1)).isInstanceOf(ResourceAccessException.class));
        }
    }
}
