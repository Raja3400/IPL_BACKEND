package com.ipl.prediction.user;

import com.ipl.prediction.auth.security.AuthenticatedUser;
import com.ipl.prediction.user.dto.MeResponse;
import com.ipl.prediction.user.dto.ProfileResponse;
import com.ipl.prediction.user.dto.UpsertProfileRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserProfileService userProfileService;

    public UserController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/users/me")
    public MeResponse me(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return userProfileService.getCurrentUser(authenticatedUser);
    }

    @GetMapping("/profile")
    public ProfileResponse getProfile(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return userProfileService.getProfile(authenticatedUser);
    }

    @PutMapping("/profile")
    public ProfileResponse upsertProfile(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            @Valid @RequestBody UpsertProfileRequest request
    ) {
        return userProfileService.upsertProfile(authenticatedUser, request);
    }
}
