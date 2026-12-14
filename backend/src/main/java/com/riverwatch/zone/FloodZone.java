package com.riverwatch.zone;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "flood_zone")
public class FloodZone {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "zone_id")
    private Long zoneId;

    @Column(name = "barangay_id", nullable = false)
    private Long barangayId;

    @Column(nullable = false)
    private String name;

    @Column(name = "risk_level", nullable = false)
    private String riskLevel;

    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected FloodZone() {}
    public FloodZone(Long barangayId) { this.barangayId = barangayId; }

    public Long getZoneId() { return zoneId; }
    public Long getBarangayId() { return barangayId; }
    public String getName() { return name; }
    public void setName(String v) { this.name = v; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String v) { this.riskLevel = v; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal v) { this.latitude = v; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal v) { this.longitude = v; }
}
