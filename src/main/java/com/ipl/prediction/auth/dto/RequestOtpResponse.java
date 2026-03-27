package com.ipl.prediction.auth.dto;

public record RequestOtpResponse(
        String message,
        long expiresInSeconds,
        String demoOtp
) {
}
