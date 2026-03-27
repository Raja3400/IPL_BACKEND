package com.ipl.prediction.auth;

import com.ipl.prediction.auth.dto.AuthResponse;
import com.ipl.prediction.auth.dto.FirebaseLoginRequest;
import com.ipl.prediction.auth.dto.RequestOtpRequest;
import com.ipl.prediction.auth.dto.RequestOtpResponse;
import com.ipl.prediction.auth.dto.VerifyOtpRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/request-otp")
    public RequestOtpResponse requestOtp(@Valid @RequestBody RequestOtpRequest request) {
        return authService.requestOtp(request);
    }

    @PostMapping("/verify-otp")
    public AuthResponse verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return authService.verifyOtp(request);
    }

    @PostMapping("/firebase-login")
    public AuthResponse firebaseLogin(@Valid @RequestBody FirebaseLoginRequest request) {
        return authService.firebaseLogin(request);
    }
}
