package com.quickbite.restaurant.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class GatewayIdentityVerifier {

    private final byte[] secret;

    public GatewayIdentityVerifier(
            @Value("${quickbite.gateway.identity-secret}") String value) {

        this.secret = Base64.getDecoder().decode(value);

        if (secret.length < 32) {
            throw new IllegalStateException(
                    "Gateway identity secret must be at least 32 bytes");
        }
    }

    public String verify(String assertion, String method, String path) {

        if (assertion == null || assertion.isBlank()) {
            throw new SecurityException("Missing Gateway identity");
        }

        try {
            String[] parts = assertion.split("\\.", -1);

            if (parts.length != 3) {
                throw new SecurityException("Invalid identity format");
            }

            String payload = parts[0] + "." + parts[1];

            long expiresAt = Long.parseLong(parts[1]);
            long now = Instant.now().getEpochSecond();

            if (expiresAt < now || expiresAt > now + 30) {
                throw new SecurityException("Expired or invalid identity");
            }

            String signedData =
                    payload + "\n" + method + "\n" + path;

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));

            byte[] expected = mac.doFinal(
                    signedData.getBytes(StandardCharsets.UTF_8));

            byte[] supplied =
                    Base64.getUrlDecoder().decode(parts[2]);

            if (!MessageDigest.isEqual(expected, supplied)) {
                throw new SecurityException("Invalid Gateway signature");
            }

            String email = new String(
                    Base64.getUrlDecoder().decode(parts[0]),
                    StandardCharsets.UTF_8);

            if (email.isBlank()) {
                throw new SecurityException("Missing user email");
            }

            return email;

        } catch (SecurityException e) {
            throw e;
        } catch (Exception e) {
            throw new SecurityException("Invalid Gateway identity", e);
        }
    }
}