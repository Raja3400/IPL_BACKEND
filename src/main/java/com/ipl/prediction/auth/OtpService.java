package com.ipl.prediction.auth;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;

@Service
public class OtpService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final OtpStore otpStore;
    private final AuthProperties authProperties;

    public OtpService(OtpStore otpStore, AuthProperties authProperties) {
        this.otpStore = otpStore;
        this.authProperties = authProperties;
    }

    public OtpPayload generate(String mobileNumber) {
        String code = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        Duration ttl = Duration.ofMinutes(authProperties.otp().ttlMinutes());
        otpStore.save(mobileNumber, code, ttl);
        return new OtpPayload(code, ttl.getSeconds());
    }

    public boolean verify(String mobileNumber, String code) {
        return otpStore.get(mobileNumber)
                .filter(storedCode -> storedCode.equals(code))
                .map(match -> {
                    otpStore.delete(mobileNumber);
                    return true;
                })
                .orElse(false);
    }
}
