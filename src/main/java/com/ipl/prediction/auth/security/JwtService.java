package com.ipl.prediction.auth.security;

import com.ipl.prediction.auth.AuthProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final AuthProperties authProperties;

    public JwtService(AuthProperties authProperties) {
        this.authProperties = authProperties;
    }

    public String generateToken(AuthenticatedUser user) {
        Instant now = Instant.now();
        Instant expiry = now.plus(Duration.ofMinutes(authProperties.jwt().expirationMinutes()));

        return Jwts.builder()
                .subject(String.valueOf(user.id()))
                .claim("mobileNumber", user.mobileNumber())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey())
                .compact();
    }

    public AuthenticatedUser parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return new AuthenticatedUser(Long.valueOf(claims.getSubject()), claims.get("mobileNumber", String.class));
    }

    public long getExpirationSeconds() {
        return Duration.ofMinutes(authProperties.jwt().expirationMinutes()).getSeconds();
    }

    private SecretKey signingKey() {
        String secret = authProperties.jwt().secret();
        try {
            return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        } catch (RuntimeException ignored) {
            return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        }
    }
}
