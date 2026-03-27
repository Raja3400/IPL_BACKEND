package com.ipl.prediction.user.dto;

public record ProfileResponse(
        Long id,
        String mobileNumber,
        String name,
        String city,
        String state,
        String country,
        boolean profileCompleted
) {
}
