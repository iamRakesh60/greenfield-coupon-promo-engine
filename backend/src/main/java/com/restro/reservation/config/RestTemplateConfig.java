package com.restro.reservation.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        // Plain RestTemplate - relies on the JDK's default HttpURLConnection
        // settings, which is fine for calling our fast, local SMS mock.
        return new RestTemplate();
    }
}
