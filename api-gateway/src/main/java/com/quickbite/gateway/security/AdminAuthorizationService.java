package com.quickbite.gateway.security;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

@Service
public class AdminAuthorizationService {

    private final WebClient webClient;

    public AdminAuthorizationService(
            @Value("${quickbite.user-service.base-url}")
            String baseUrl,

            @Value("${quickbite.internal-api-key}")
            String internalApiKey) {

        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(
                        "X-Internal-Api-Key",
                        internalApiKey)
                .build();
    }

    public Mono<Boolean> isAdmin(String email) {

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/internal/users/auth")
                        .queryParam("email", email)
                        .build())
                .retrieve()
                .bodyToMono(UserAuthResponse.class)
                .timeout(Duration.ofSeconds(3))
                .map(user ->
                        user.id() != null &&
                        user.email() != null &&
                        user.email().equalsIgnoreCase(email) &&
                        "ADMIN".equals(user.role()))
                .defaultIfEmpty(false);
    }

    public record UserAuthResponse(
            Long id,
            String email,
            String role) {
    }
}