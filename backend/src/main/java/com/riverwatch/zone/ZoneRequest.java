package com.riverwatch.zone;

import jakarta.validation.constraints.*;

public record ZoneRequest(
        @NotBlank(message = "Zone name is required.")
        @Size(max = 100, message = "Zone name must be 100 characters or fewer.")
        String name,

        @NotBlank(message = "Choose a risk level.")
        @Pattern(regexp = "LOW|MODERATE|HIGH", message = "Risk level must be Low, Moderate or High.")
        String riskLevel) {}
