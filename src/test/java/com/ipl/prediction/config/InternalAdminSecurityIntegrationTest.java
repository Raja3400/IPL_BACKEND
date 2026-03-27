package com.ipl.prediction.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InternalAdminSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void resetUsers() {
        jdbcTemplate.update("DELETE FROM app_user WHERE mobile_number LIKE '+91976666%'");
    }

    @Test
    void internalAdminEndpointsRequireBasicAuth() throws Exception {
        mockMvc.perform(get("/api/internal/dashboard/summary"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidBasicAuthIsRejected() throws Exception {
        mockMvc.perform(get("/api/internal/dashboard/summary")
                        .header("Authorization", basic("admin", "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validBasicAuthGrantsAccess() throws Exception {
        mockMvc.perform(get("/api/internal/dashboard/summary")
                        .header("Authorization", basic("admin", "change-me")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void jwtProtectedUserEndpointStillWorks() throws Exception {
        String token = authenticate("+919766660001");

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mobileNumber").value("+919766660001"));
    }

    private String authenticate(String mobileNumber) throws Exception {
        String otpResponse = mockMvc.perform(post("/api/auth/request-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mobileNumber", mobileNumber))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String otp = objectMapper.readTree(otpResponse).get("demoOtp").asText();
        String verifyResponse = mockMvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mobileNumber", mobileNumber, "otp", otp))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode responseJson = objectMapper.readTree(verifyResponse);
        return responseJson.get("accessToken").asText();
    }

    private String basic(String username, String password) {
        return "Basic " + Base64.getEncoder().encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
    }
}
