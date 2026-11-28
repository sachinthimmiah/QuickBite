package com.quickbite.notification.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient restClient(
            @Value("${quickbite.user-service.base-url:http://localhost:8081}")
            String baseUrl) {

        return RestClient.create(baseUrl);
    }
}