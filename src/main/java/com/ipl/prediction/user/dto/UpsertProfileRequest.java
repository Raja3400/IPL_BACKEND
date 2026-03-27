package com.ipl.prediction.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpsertProfileRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 120, message = "Name must be at most 120 characters")
        String name,

        @NotBlank(message = "City is required")
        @Size(max = 120, message = "City must be at most 120 characters")
        String city,

        @NotBlank(message = "State is required")
        @Size(max = 120, message = "State must be at most 120 characters")
        String state,

        @NotBlank(message = "Country is required")
        @Size(max = 120, message = "Country must be at most 120 characters")
        String country
) {
}
