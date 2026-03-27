package com.ipl.prediction.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(Jwt jwt, Otp otp) {

    public record Jwt(String secret, long expirationMinutes) {
    }

    public record Otp(long ttlMinutes, boolean demoOtpEnabled, String storeType) {
    }
}
