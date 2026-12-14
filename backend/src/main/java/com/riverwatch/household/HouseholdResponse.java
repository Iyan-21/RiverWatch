package com.riverwatch.household;

import java.time.Instant;

public record HouseholdResponse(Long householdId, String householdName, String addressDescription, Long zoneId,
                                String zoneName, int memberCount, String contactNumber, boolean notifyEnabled,
                                boolean telegramLinked, String verificationStatus, Instant updatedAt) {}
