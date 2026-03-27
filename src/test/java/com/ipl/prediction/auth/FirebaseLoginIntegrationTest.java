package com.ipl.prediction.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.auth.FirebaseAuth;
import com.ipl.prediction.common.exception.UnauthorizedException;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FirebaseLoginIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StubFirebaseTokenService firebaseTokenService;

    @BeforeEach
    void setUp() {
        firebaseTokenService.reset();
    }

    @Test
    void validFirebaseTokenCreatesUserAndReturnsAppJwt() throws Exception {
        firebaseTokenService.returnIdentity(new FirebaseTokenService.FirebaseIdentity("firebase-uid-1", "+917891234560"));

        String response = mockMvc.perform(post("/api/auth/firebase-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"valid-firebase-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.mobileNumber").value("+917891234560"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode responseJson = objectMapper.readTree(response);
        String accessToken = responseJson.get("accessToken").asText();

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mobileNumber").value("+917891234560"));
    }

    @Test
    void validFirebaseTokenFindsExistingUserAndReturnsAppJwt() throws Exception {
        String otpResponse = mockMvc.perform(post("/api/auth/request-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mobileNumber\":\"+911593578460\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String otp = objectMapper.readTree(otpResponse).get("demoOtp").asText();
        mockMvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(("{\"mobileNumber\":\"+911593578460\",\"otp\":\"%s\"}").formatted(otp)))
                .andExpect(status().isOk());

        firebaseTokenService.returnIdentity(new FirebaseTokenService.FirebaseIdentity("firebase-uid-2", "+911593578460"));

        mockMvc.perform(post("/api/auth/firebase-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"existing-user-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mobileNumber").value("+911593578460"));
    }

    @Test
    void rejectsInvalidFirebaseToken() throws Exception {
        firebaseTokenService.throwError(new UnauthorizedException("Invalid or expired Firebase ID token"));

        mockMvc.perform(post("/api/auth/firebase-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"bad-token\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired Firebase ID token"));
    }

    @Test
    void rejectsFirebaseTokenWithoutPhoneNumber() throws Exception {
        firebaseTokenService.throwError(new UnauthorizedException("Firebase token does not contain a phone number"));

        mockMvc.perform(post("/api/auth/firebase-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"missing-phone-token\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Firebase token does not contain a phone number"));
    }

    @TestConfiguration
    static class FirebaseTokenServiceTestConfig {

        @Bean
        @Primary
        StubFirebaseTokenService stubFirebaseTokenService(ConfigurableListableBeanFactory beanFactory) {
            return new StubFirebaseTokenService(beanFactory.getBeanProvider(FirebaseAuth.class));
        }
    }

    static class StubFirebaseTokenService extends FirebaseTokenService {

        private Function<String, FirebaseIdentity> responder = token -> {
            throw new UnauthorizedException("Invalid or expired Firebase ID token");
        };

        StubFirebaseTokenService(org.springframework.beans.factory.ObjectProvider<FirebaseAuth> firebaseAuthProvider) {
            super(firebaseAuthProvider);
        }

        void returnIdentity(FirebaseIdentity identity) {
            this.responder = token -> identity;
        }

        void throwError(RuntimeException exception) {
            this.responder = token -> {
                throw exception;
            };
        }

        void reset() {
            this.responder = token -> {
                throw new UnauthorizedException("Invalid or expired Firebase ID token");
            };
        }

        @Override
        public FirebaseIdentity verify(String idToken) {
            return responder.apply(idToken);
        }
    }
}
