package com.riverwatch.threshold;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** FR-008, FR-010: field-level validation for a rainfall threshold. */
public record ThresholdRequest(
        @NotBlank(message = "Name is required.")
        @Size(max = 100, message = "Name must be 100 characters or fewer.")
        String name,

        @NotNull(message = "Rainfall in mm is required.")
        @DecimalMin(value = "0.0", inclusive = false, message = "Rainfall must be greater than 0 mm.")
        @DecimalMax(value = "500.0", message = "Rainfall must not be more than 500 mm.")
        @Digits(integer = 3, fraction = 1, message = "Use at most one decimal place, for example 60.5.")
        BigDecimal rainfallMm,

        @NotNull(message = "Window in hours is required.")
        @Min(value = 1, message = "Window must be between 1 and 72 hours.")
        @Max(value = 72, message = "Window must be between 1 and 72 hours.")
        Integer windowHours,

        @NotBlank(message = "Choose a severity.")
        @Pattern(regexp = "ADVISORY|WARNING|CRITICAL", message = "Severity must be Advisory, Warning or Critical.")
        String severity,

        Boolean active) {}
