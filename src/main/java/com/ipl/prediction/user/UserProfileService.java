package com.ipl.prediction.user;

import com.ipl.prediction.auth.security.AuthenticatedUser;
import com.ipl.prediction.common.exception.UnauthorizedException;
import com.ipl.prediction.user.dto.MeResponse;
import com.ipl.prediction.user.dto.ProfileResponse;
import com.ipl.prediction.user.dto.UpsertProfileRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProfileService {

    private final UserRepository userRepository;

    public UserProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public MeResponse getCurrentUser(AuthenticatedUser authenticatedUser) {
        User user = getUser(authenticatedUser);
        return new MeResponse(user.getId(), user.getMobileNumber(), user.isProfileComplete());
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(AuthenticatedUser authenticatedUser) {
        return mapToProfileResponse(getUser(authenticatedUser));
    }

    @Transactional
    public ProfileResponse upsertProfile(AuthenticatedUser authenticatedUser, UpsertProfileRequest request) {
        User user = getUser(authenticatedUser);
        user.updateProfile(
                request.name().trim(),
                request.city().trim(),
                request.state().trim(),
                request.country().trim()
        );
        return mapToProfileResponse(userRepository.save(user));
    }

    private User getUser(AuthenticatedUser authenticatedUser) {
        return userRepository.findById(authenticatedUser.id())
                .orElseThrow(() -> new UnauthorizedException("Authenticated user was not found"));
    }

    private ProfileResponse mapToProfileResponse(User user) {
        return new ProfileResponse(
                user.getId(),
                user.getMobileNumber(),
                user.getName(),
                user.getCity(),
                user.getState(),
                user.getCountry(),
                user.isProfileComplete()
        );
    }
}
