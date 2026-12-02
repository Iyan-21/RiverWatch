package com.riverwatch.household;

import jakarta.validation.constraints.*;

/** FR-016, FR-017: household registration fields and their validation. */
public record HouseholdRequest(
        @NotBlank(message = "Household name is required.")
        @Size(max = 120, message = "Household name must be 120 characters or fewer.")
        String householdName,

        @NotBlank(message = "Address description is required.")
        @Size(max = 255, message = "Address must be 255 characters or fewer.")
        String addressDescription,

        @NotNull(message = "Choose your flood zone.")
        Long zoneId,

        @NotNull(message = "Number of household members is required.")
        @Min(value = 1, message = "There must be at least 1 member.")
        @Max(value = 50, message = "Members cannot be more than 50.")
        Integer memberCount,

        @NotBlank(message = "Contact number is required.")
        @Pattern(regexp = "^(\\+63|0)9\\d{9}$", message = "Use a Philippine mobile number like 09171234567 or +639171234567.")
        String contactNumber,

        Boolean notifyEnabled) {}
