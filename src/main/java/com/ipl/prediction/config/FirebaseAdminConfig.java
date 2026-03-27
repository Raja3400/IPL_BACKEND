package com.ipl.prediction.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

@Configuration
public class FirebaseAdminConfig {

    private static final String FIREBASE_APP_NAME = "ipl-prediction-app";

    @Bean
    @ConditionalOnExpression(
            "T(org.springframework.util.StringUtils).hasText('${firebase.service-account-path:}') " +
            "|| T(org.springframework.util.StringUtils).hasText('${firebase.service-account-json-base64:}')"
    )
    public FirebaseApp firebaseApp(
            @Value("${firebase.project-id:}") String projectId,
            @Value("${firebase.service-account-path:}") String serviceAccountPath,
            @Value("${firebase.service-account-json-base64:}") String serviceAccountJsonBase64
    ) throws IOException {
        return FirebaseApp.getApps().stream()
                .filter(app -> FIREBASE_APP_NAME.equals(app.getName()))
                .findFirst()
                .orElseGet(() -> initializeFirebaseApp(projectId, serviceAccountPath, serviceAccountJsonBase64));
    }

    @Bean
    @ConditionalOnExpression(
            "T(org.springframework.util.StringUtils).hasText('${firebase.service-account-path:}') " +
            "|| T(org.springframework.util.StringUtils).hasText('${firebase.service-account-json-base64:}')"
    )
    public FirebaseAuth firebaseAuth(FirebaseApp firebaseApp) {
        return FirebaseAuth.getInstance(firebaseApp);
    }

    private FirebaseApp initializeFirebaseApp(String projectId, String serviceAccountPath, String serviceAccountJsonBase64) {
        try (InputStream serviceAccountStream = openServiceAccountStream(serviceAccountPath, serviceAccountJsonBase64)) {
            FirebaseOptions.Builder optionsBuilder = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccountStream));

            if (StringUtils.hasText(projectId)) {
                optionsBuilder.setProjectId(projectId);
            }

            return FirebaseApp.initializeApp(optionsBuilder.build(), FIREBASE_APP_NAME);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to initialize Firebase Admin SDK", exception);
        }
    }

    private InputStream openServiceAccountStream(String serviceAccountPath, String serviceAccountJsonBase64) throws IOException {
        if (StringUtils.hasText(serviceAccountJsonBase64)) {
            byte[] decodedJson = Base64.getDecoder().decode(serviceAccountJsonBase64);
            return new ByteArrayInputStream(decodedJson);
        }

        if (StringUtils.hasText(serviceAccountPath)) {
            return Files.newInputStream(Path.of(serviceAccountPath));
        }

        throw new IllegalStateException("Firebase Admin SDK is not configured");
    }
}
