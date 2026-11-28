package com.quickbite.gateway.security;

import java.time.Instant;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Component
public class JwtAuthenticationFilter
        implements GlobalFilter, Ordered {

    private final JwtService jwtService;

    private final TokenBlacklistService tokenBlacklistService;

    private final UserTokenInvalidationService
            userTokenInvalidationService;

    private final GatewayIdentityService gatewayIdentityService;

    private final AdminAuthorizationService adminAuthorizationService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            TokenBlacklistService tokenBlacklistService,
            UserTokenInvalidationService userTokenInvalidationService,
            GatewayIdentityService gatewayIdentityService,
            AdminAuthorizationService adminAuthorizationService) {

        this.jwtService = jwtService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.userTokenInvalidationService =
                userTokenInvalidationService;
        this.gatewayIdentityService = gatewayIdentityService;
        this.adminAuthorizationService = adminAuthorizationService;
    }

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain) {

        ServerWebExchange safeExchange = exchange.mutate()
                .request(exchange.getRequest().mutate()
                        .headers(headers -> {

                            headers.remove("X-Gateway-Identity");
                            headers.remove("X-User-Email");
                            headers.remove("X-User-Id");
                            headers.remove("X-User-Role");
                            headers.remove("X-Internal-Api-Key");

                        })
                        .build())
                .build();

        String path = safeExchange.getRequest()
                .getURI().getPath();

        String rawPath = safeExchange.getRequest()
                .getURI().getRawPath();

        String method = safeExchange.getRequest()
                .getMethod().name();

        if (!rawPath.equals(path) ||
                path.contains("//") ||
                path.contains(";") ||
                path.contains("\\") ||
                path.contains("/../") ||
                path.contains("/./") ||
                path.endsWith("/..") ||
                path.endsWith("/.")) {

            safeExchange.getResponse()
                    .setStatusCode(HttpStatus.BAD_REQUEST);

            return safeExchange.getResponse().setComplete();
        }

        if (matchesPath(path, "/api/internal/users")) {

            return forbidden(safeExchange);
        }

        if (isPublicPath(path, method)) {

            return chain.filter(safeExchange);
        }

        String authHeader = safeExchange.getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null ||
                !authHeader.startsWith("Bearer ")) {

            return unauthorized(safeExchange);
        }

        String token = authHeader.substring(7);

        if (!jwtService.validateToken(token)) {

            return unauthorized(safeExchange);
        }

        String email = jwtService.extractEmail(token);

        Instant tokenIssuedAt =
                jwtService.getTokenIssuedAt(token);

        return tokenBlacklistService
                .isTokenBlacklisted(token)
                .flatMap(blacklisted -> {

                    if (blacklisted) {

                        return unauthorized(safeExchange);
                    }

                    return userTokenInvalidationService
                            .getInvalidAfter(email)
                            .flatMap(invalidAfter -> {

                                if (!tokenIssuedAt
                                        .isAfter(invalidAfter)) {

                                    return unauthorized(safeExchange);
                                }

                                if (isAdminPath(path, method)) {

                                    return adminAuthorizationService
                                            .isAdmin(email)
                                            .onErrorReturn(false)
                                            .flatMap(isAdmin -> {

                                                if (!isAdmin) {

                                                    return forbidden(
                                                            safeExchange);
                                                }

                                                return forwardRequest(
                                                        safeExchange,
                                                        chain,
                                                        email,
                                                        path);
                                            });
                                }

                                return forwardRequest(
                                        safeExchange,
                                        chain,
                                        email,
                                        path);
                            });
                });
    }

    private Mono<Void> forwardRequest(
            ServerWebExchange exchange,
            GatewayFilterChain chain,
            String email,
            String path) {

        if (matchesPath(path, "/api/restaurants") ||
                matchesPath(path, "/api/menu-items")) {

            String assertion =
                    gatewayIdentityService.createAssertion(
                            email,
                            exchange.getRequest()
                                    .getMethod().name(),
                            exchange.getRequest()
                                    .getURI().getRawPath());

            ServerWebExchange signedExchange =
                    exchange.mutate()
                            .request(exchange.getRequest()
                                    .mutate()
                                    .header(
                                            "X-Gateway-Identity",
                                            assertion)
                                    .build())
                            .build();

            return chain.filter(signedExchange);
        }

        return chain.filter(exchange);
    }

    private boolean isAdminPath(
            String path,
            String method) {

        return matchesPath(path, "/api/users/admin")

                || matchesPath(path, "/api/orders/admin")

                || matchesPath(path, "/api/payments/admin")

                || matchesPath(path, "/api/dlt")

                || path.matches(
                        "/api/users/[^/]+/role/?")

                || path.matches(
                        "/api/payments/[^/]+/refund/?");
    }

    private boolean matchesPath(
            String path,
            String prefix) {

        return path.equals(prefix) ||
                path.startsWith(prefix + "/");
    }

    private Mono<Void> unauthorized(
            ServerWebExchange exchange) {

        exchange.getResponse()
                .setStatusCode(HttpStatus.UNAUTHORIZED);

        return exchange.getResponse().setComplete();
    }

    private Mono<Void> forbidden(
            ServerWebExchange exchange) {

        exchange.getResponse()
                .setStatusCode(HttpStatus.FORBIDDEN);

        return exchange.getResponse().setComplete();
    }

    private boolean isPublicPath(
            String path,
            String method) {

        if ("POST".equals(method)) {

            return path.equals("/api/users/register")
                    || path.equals("/api/users/login")
                    || path.equals("/api/users/forgot-pass")
                    || path.equals("/api/users/reset-pass");
        }

        return "GET".equals(method) &&
                path.equals("/api/restaurants/health");
    }

    @Override
    public int getOrder() {

        return -1;
    }
}