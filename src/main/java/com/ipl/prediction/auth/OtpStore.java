package com.ipl.prediction.auth;

import java.time.Duration;
import java.util.Optional;

public interface OtpStore {

    void save(String mobileNumber, String code, Duration ttl);

    Optional<String> get(String mobileNumber);

    void delete(String mobileNumber);
}
