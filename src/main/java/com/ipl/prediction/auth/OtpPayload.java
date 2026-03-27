package com.ipl.prediction.auth;

public record OtpPayload(String code, long expiresInSeconds) {
}
