package com.ipl.prediction.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RequestOtpRequest(
        @NotBlank(message = "mobileNumber is required")
        @Pattern(regexp = "^\\+?[1-9]\\d{9,14}$", message = "mobileNumber must be a valid international mobile number")
        String mobileNumber
) {
}
