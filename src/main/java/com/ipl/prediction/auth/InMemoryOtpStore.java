package com.ipl.prediction.auth;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ConditionalOnProperty(prefix = "app.auth.otp", name = "store-type", havingValue = "in-memory")
public class InMemoryOtpStore implements OtpStore {

    private final ConcurrentHashMap<String, Entry> store = new ConcurrentHashMap<>();

    @Override
    public void save(String mobileNumber, String code, Duration ttl) {
        store.put(mobileNumber, new Entry(code, Instant.now().plus(ttl)));
    }

    @Override
    public Optional<String> get(String mobileNumber) {
        Entry entry = store.get(mobileNumber);
        if (entry == null) {
            return Optional.empty();
        }
        if (entry.expiresAt().isBefore(Instant.now())) {
            store.remove(mobileNumber);
            return Optional.empty();
        }
        return Optional.of(entry.code());
    }

    @Override
    public void delete(String mobileNumber) {
        store.remove(mobileNumber);
    }

    private record Entry(String code, Instant expiresAt) {
    }
}
