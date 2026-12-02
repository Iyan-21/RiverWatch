package com.riverwatch.threshold;

import java.math.BigDecimal;
import java.time.Instant;

public record ThresholdResponse(Long thresholdId, String name, BigDecimal rainfallMm, int windowHours,
                                String severity, boolean active, Instant createdAt, Instant updatedAt) {
    public static ThresholdResponse of(RainfallThreshold t) {
        return new ThresholdResponse(t.getThresholdId(), t.getName(), t.getRainfallMm(), t.getWindowHours(),
                t.getSeverity().name(), t.isActive(), t.getCreatedAt(), t.getUpdatedAt());
    }
}
