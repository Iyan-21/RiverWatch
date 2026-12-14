package com.riverwatch.zone;

public record ZoneResponse(Long zoneId, String name, String riskLevel) {
    public static ZoneResponse of(FloodZone z) { return new ZoneResponse(z.getZoneId(), z.getName(), z.getRiskLevel()); }
}
