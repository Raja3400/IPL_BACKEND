package com.ipl.prediction.auth;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

@Component
@ConditionalOnProperty(prefix = "app.auth.otp", name = "store-type", havingValue = "redis", matchIfMissing = true)
public class RedisOtpStore implements OtpStore {

    private static final String KEY_PREFIX = "auth:otp:";

    private final StringRedisTemplate stringRedisTemplate;

    public RedisOtpStore(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public void save(String mobileNumber, String code, Duration ttl) {
        stringRedisTemplate.opsForValue().set(key(mobileNumber), code, ttl);
    }

    @Override
    public Optional<String> get(String mobileNumber) {
        return Optional.ofNullable(stringRedisTemplate.opsForValue().get(key(mobileNumber)));
    }

    @Override
    public void delete(String mobileNumber) {
        stringRedisTemplate.delete(key(mobileNumber));
    }

    private String key(String mobileNumber) {
        return KEY_PREFIX + mobileNumber;
    }
}
