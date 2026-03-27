package com.ipl.prediction.auth;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.ipl.prediction.common.exception.UnauthorizedException;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
public class FirebaseTokenService {

    private final ObjectProvider<FirebaseAuth> firebaseAuthProvider;

    public FirebaseTokenService(ObjectProvider<FirebaseAuth> firebaseAuthProvider) {
        this.firebaseAuthProvider = firebaseAuthProvider;
    }

    public FirebaseIdentity verify(String idToken) {
        FirebaseAuth firebaseAuth = firebaseAuthProvider.getIfAvailable();
        if (firebaseAuth == null) {
            throw new IllegalStateException("Firebase authentication is not configured on the backend");
        }

        try {
            FirebaseToken decodedToken = firebaseAuth.verifyIdToken(idToken);
            String phoneNumber = extractPhoneNumber(decodedToken);
            if (phoneNumber == null || phoneNumber.isBlank()) {
                throw new UnauthorizedException("Firebase token does not contain a phone number");
            }

            return new FirebaseIdentity(decodedToken.getUid(), MobileNumberNormalizer.normalize(phoneNumber));
        } catch (FirebaseAuthException exception) {
            throw new UnauthorizedException("Invalid or expired Firebase ID token");
        }
    }

    private String extractPhoneNumber(FirebaseToken decodedToken) {
        Map<String, Object> claims = decodedToken.getClaims();
        if (claims == null) {
            return null;
        }

        Object phoneNumber = claims.get("phone_number");
        return phoneNumber instanceof String ? (String) phoneNumber : null;
    }

    public record FirebaseIdentity(String firebaseUid, String phoneNumber) {
    }
}
