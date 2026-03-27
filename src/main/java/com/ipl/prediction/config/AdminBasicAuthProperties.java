package com.ipl.prediction.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.admin.basic-auth")
public record AdminBasicAuthProperties(
        @NotBlank String username,
        @NotBlank String password
) {
}
