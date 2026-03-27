package com.ipl.prediction.auth;

import com.ipl.prediction.auth.dto.AuthResponse;
import com.ipl.prediction.auth.dto.FirebaseLoginRequest;
import com.ipl.prediction.auth.dto.RequestOtpRequest;
import com.ipl.prediction.auth.dto.RequestOtpResponse;
import com.ipl.prediction.auth.dto.VerifyOtpRequest;
import com.ipl.prediction.auth.security.AuthenticatedUser;
import com.ipl.prediction.auth.security.JwtService;
import com.ipl.prediction.common.exception.UnauthorizedException;
import com.ipl.prediction.user.User;
import com.ipl.prediction.user.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final OtpService otpService;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final AuthProperties authProperties;
    private final FirebaseTokenService firebaseTokenService;

    public AuthService(
            OtpService otpService,
            UserRepository userRepository,
            JwtService jwtService,
            AuthProperties authProperties,
            FirebaseTokenService firebaseTokenService
    ) {
        this.otpService = otpService;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.authProperties = authProperties;
        this.firebaseTokenService = firebaseTokenService;
    }

    public RequestOtpResponse requestOtp(RequestOtpRequest request) {
        String mobileNumber = MobileNumberNormalizer.normalize(request.mobileNumber());
        OtpPayload otpPayload = otpService.generate(mobileNumber);
        String demoOtp = authProperties.otp().demoOtpEnabled() ? otpPayload.code() : null;
        return new RequestOtpResponse("OTP generated successfully", otpPayload.expiresInSeconds(), demoOtp);
    }

    public AuthResponse verifyOtp(VerifyOtpRequest request) {
        String mobileNumber = MobileNumberNormalizer.normalize(request.mobileNumber());
        boolean valid = otpService.verify(mobileNumber, request.otp());
        if (!valid) {
            throw new UnauthorizedException("Invalid OTP");
        }

        User user = userRepository.findByMobileNumber(mobileNumber)
                .orElseGet(() -> userRepository.save(new User(mobileNumber)));

        return issueJwt(user);
    }

    public AuthResponse firebaseLogin(FirebaseLoginRequest request) {
        FirebaseTokenService.FirebaseIdentity firebaseIdentity = firebaseTokenService.verify(request.idToken());

        User user = userRepository.findByFirebaseUid(firebaseIdentity.firebaseUid())
                .or(() -> userRepository.findByMobileNumber(firebaseIdentity.phoneNumber()))
                .map(existingUser -> {
                    if (existingUser.getFirebaseUid() == null || existingUser.getFirebaseUid().isBlank()) {
                        existingUser.updateFirebaseUid(firebaseIdentity.firebaseUid());
                        return userRepository.save(existingUser);
                    }
                    return existingUser;
                })
                .orElseGet(() -> userRepository.save(new User(firebaseIdentity.phoneNumber(), firebaseIdentity.firebaseUid())));

        return issueJwt(user);
    }

    private AuthResponse issueJwt(User user) {
        AuthenticatedUser authenticatedUser = new AuthenticatedUser(user.getId(), user.getMobileNumber());
        return new AuthResponse(
                jwtService.generateToken(authenticatedUser),
                "Bearer",
                jwtService.getExpirationSeconds(),
                user.getId(),
                user.getMobileNumber()
        );
    }
}
